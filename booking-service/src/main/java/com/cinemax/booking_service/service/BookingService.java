package com.cinemax.booking_service.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import org.apache.kafka.common.errors.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.booking_service.dto.SeatStatus;
import com.cinemax.booking_service.dto.enums.AvailabilityState;
import com.cinemax.booking_service.dto.request.CreateBookingRequest;
import com.cinemax.booking_service.dto.request.LockSeatsRequest;
import com.cinemax.booking_service.dto.response.BookingResponse;
import com.cinemax.booking_service.dto.response.LockSeatsResponse;
import com.cinemax.booking_service.dto.response.PageResponse;
import com.cinemax.booking_service.dto.response.SeatAvailabilityResponse;
import com.cinemax.booking_service.dto.response.SeatDetail;
import com.cinemax.booking_service.dto.response.SeatPriceDetail;
import com.cinemax.booking_service.entity.BookedSeat;
import com.cinemax.booking_service.entity.Booking;
import com.cinemax.booking_service.entity.enums.BookingStatus;
import com.cinemax.booking_service.exception.BookingException;
import com.cinemax.booking_service.repository.BookedSeatRepository;
import com.cinemax.booking_service.repository.BookingRepository;
import com.cinemax.booking_service.service.MovieServiceClient.ShowDetails;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository    bookingRepository;
    private final BookedSeatRepository bookedSeatRepository;
    private final SeatLockService      seatLockService;
    private final MovieServiceClient   movieServiceClient;
    private final KafkaEventPublisher  eventPublisher;

    @Value("${seat-lock.ttl-seconds:300}")
    private long seatLockTtlSeconds;

    // ------------------------------------------------------------------ //
    //  Step 1: Lock seats
    //  Client calls this first → receives a lockToken valid for 5 minutes
    // ------------------------------------------------------------------ //

    public LockSeatsResponse lockSeats(LockSeatsRequest req, UUID userId, String bearerToken) {
        ShowDetails show = movieServiceClient.getShowDetails(req.showId(), bearerToken);

        if (show.availableSeats() < req.seatIds().size()) {
            throw new BookingException("Not enough seats available");
        }

        // Lock seats atomically via Lua script
        String lockToken = seatLockService.lockSeats(req.showId(), userId, req.seatIds());

        // Fetch dynamic pricing for each seat
        List<SeatPriceDetail> pricing = new ArrayList<>();
        for (String seatId : req.seatIds()) {
            // Derive seat type from seatId convention: "VIP-3" → VIP, "A1" → REGULAR
            String seatType = deriveSeatType(seatId, show);
            BigDecimal price = movieServiceClient.getSeatPrice(req.showId(), seatType, bearerToken);
            pricing.add(new SeatPriceDetail(seatId, seatType, price));
        }

        log.info("Seats locked — showId={}, userId={}, seats={}", req.showId(), userId, req.seatIds());

        return new LockSeatsResponse(
            true, lockToken, seatLockTtlSeconds, req.seatIds(), pricing
        );
    }

    // ------------------------------------------------------------------ //
    //  Step 2: Create booking
    //  Validates lock token, persists booking, returns booking ID for payment
    // ------------------------------------------------------------------ //

    @Transactional
    public BookingResponse createBooking(CreateBookingRequest req, UUID userId, String bearerToken) {
        // 1. Validate lock token — prevents token replay
        boolean valid = seatLockService.isLockValid(
            req.showId(), userId, req.lockToken(), req.seatIds());
        if (!valid) {
            throw new BookingException(
                "Seat lock expired or invalid. Please re-select your seats.");
        }

        // 2. Prevent duplicate bookings for same user + show
        if (bookingRepository.existsByUserIdAndShowIdAndStatusIn(
                userId, req.showId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))) {
            throw new BookingException("You already have an active booking for this show");
        }

        // 3. Fetch show snapshot for ticket denormalization
        ShowDetails show = movieServiceClient.getShowDetails(req.showId(), bearerToken);

        // 4. Build booked seats with pricing
        List<BookedSeat> bookedSeats = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (String seatId : req.seatIds()) {
            String seatType = deriveSeatType(seatId, show);
            BigDecimal price = movieServiceClient.getSeatPrice(req.showId(), seatType, bearerToken);

            String[] parts = parseSeatId(seatId);
            bookedSeats.add(BookedSeat.builder()
                .showId(req.showId())
                .seatId(seatId)
                .seatType(seatType)
                .rowLabel(parts[0])
                .seatNumber(parts.length > 1 ? parseNumber(parts[1]) : null)
                .price(price)
                .build());

            totalAmount = totalAmount.add(price);
        }

        BigDecimal convenienceFee = totalAmount
            .multiply(new BigDecimal("0.02"))
            .min(new BigDecimal("50.00"))
            .setScale(2, java.math.RoundingMode.HALF_UP);

        // 5. Persist booking
        Booking booking = Booking.builder()
            .bookingRef(generateBookingRef())
            .userId(userId)
            .showId(req.showId())
            .showSnapshot(show.toSnapshot())
            .totalAmount(totalAmount)
            .convenienceFee(convenienceFee)
            .status(BookingStatus.PENDING)
            .expiresAt(Instant.now().plusSeconds(seatLockTtlSeconds))
            .build();

        booking = bookingRepository.save(booking);

        // Link seats to booking and save
        final Booking savedBooking = booking;
        bookedSeats.forEach(s -> s.setBooking(savedBooking));
        bookedSeatRepository.saveAll(bookedSeats);
        booking.setSeats(bookedSeats);

        log.info("Booking created — id={}, ref={}, userId={}", booking.getId(), booking.getBookingRef(), userId);
        return toResponse(booking);
    }

    // ------------------------------------------------------------------ //
    //  Seat availability — combines DB (booked) + Redis (locked)
    // ------------------------------------------------------------------ //

    public SeatAvailabilityResponse getSeatAvailability(UUID showId, String bearerToken) {
        ShowDetails show = movieServiceClient.getShowDetails(showId, bearerToken);

        // All seat IDs from screen layout (flat list)
        List<String> allSeatIds = extractAllSeatIds(show);

        // Booked seats from DB
        Set<String> bookedSeatIds = new HashSet<>(
            bookedSeatRepository.findConfirmedSeatIdsByShowId(showId));

        // Locked seats from Redis (in-flight)
        Map<String, SeatLockService.AvailabilityState> lockStates =
            seatLockService.getLockedSeats(showId, allSeatIds);

        List<SeatStatus> statuses = allSeatIds.stream().map(seatId -> {
            AvailabilityState state;
            if (bookedSeatIds.contains(seatId)) {
                state = AvailabilityState.BOOKED;
            } else if (lockStates.get(seatId) == SeatLockService.AvailabilityState.LOCKED) {
                state = AvailabilityState.LOCKED;
            } else {
                state = AvailabilityState.AVAILABLE;
            }

            String seatType = deriveSeatType(seatId, show);
            BigDecimal basePrice = show.pricing().getOrDefault(seatType, BigDecimal.ZERO);
            String[] parts = parseSeatId(seatId);
            return new SeatStatus(seatId, seatType,
                parts[0], parts.length > 1 ? parseNumber(parts[1]) : null,
                state, basePrice);
        }).toList();

        return new SeatAvailabilityResponse(showId, statuses);
    }

    // ------------------------------------------------------------------ //
    //  Booking history
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> getUserBookings(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Booking> bookings = bookingRepository.findByUserId(userId, pageable);
        return new PageResponse<>(
            bookings.getContent().stream().map(this::toResponse).toList(),
            page, size, bookings.getTotalElements(),
            bookings.getTotalPages(), bookings.isLast()
        );
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingByRef(String bookingRef, UUID userId) {
        Booking booking = bookingRepository
            .findByBookingRefAndUserId(bookingRef, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingRef));
        return toResponse(booking);
    }

    // ------------------------------------------------------------------ //
    //  Cancel (pre-payment)
    // ------------------------------------------------------------------ //

    @Transactional
    public void cancelPendingBooking(UUID bookingId, UUID userId) {
        Booking booking = bookingRepository.findByIdAndUserId(bookingId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BookingException(
                "Only PENDING bookings can be cancelled here. Use refund for confirmed bookings.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        List<String> seatIds = booking.getSeats().stream().map(BookedSeat::getSeatId).toList();
        seatLockService.releaseSeats(booking.getShowId(), seatIds);

        eventPublisher.publishSeatReleased(new KafkaEventPublisher.SeatReleasedEvent(
            booking.getShowId(), seatIds, "USER_CANCELLED", Instant.now()
        ));
        log.info("Pending booking cancelled — id={}", bookingId);
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private String generateBookingRef() {
        // Format: CX-XXXXXX (6 alphanumeric chars, uppercase)
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";  // exclude ambiguous chars 0,O,1,I
        StringBuilder sb = new StringBuilder("CX-");
        Random rnd = new Random();
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }

    private String deriveSeatType(String seatId, ShowDetails show) {
        String upper = seatId.toUpperCase();
        if (upper.startsWith("VIP"))     return "VIP";
        if (upper.startsWith("PREMIUM")) return "PREMIUM";
        return "REGULAR";
    }

    private List<String> extractAllSeatIds(ShowDetails show) {
        // In a real impl, parse show.screenLayout JSON for all seat IDs.
        // Placeholder — actual layout parsing depends on the JSONB structure from Phase 2.
        return List.of();
    }

    private String[] parseSeatId(String seatId) {
        // "A12" → ["A", "12"], "VIP-3" → ["VIP", "3"]
        return seatId.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)|-");
    }

    private Integer parseNumber(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return null; }
    }

    private BookingResponse toResponse(Booking b) {
        List<SeatDetail> seats = b.getSeats().stream().map(s ->
            new SeatDetail(s.getSeatId(), s.getSeatType(),
                s.getRowLabel(), s.getSeatNumber(), s.getPrice())
        ).toList();

        BigDecimal fee = b.getConvenienceFee() != null ? b.getConvenienceFee() : BigDecimal.ZERO;
        return new BookingResponse(
            b.getId(), b.getBookingRef(), b.getShowId(), b.getShowSnapshot(), seats,
            b.getTotalAmount(), fee, b.getTotalAmount().add(fee),
            b.getStatus(), b.getQrCodeUrl(),
            b.getExpiresAt() != null ? b.getExpiresAt().toString() : null,
            b.getCreatedAt().toString()
        );
    }
}
