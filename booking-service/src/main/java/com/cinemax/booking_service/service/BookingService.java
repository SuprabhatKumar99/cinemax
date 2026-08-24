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
import java.util.LinkedHashMap;

import org.apache.kafka.common.errors.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.booking_service.dto.ScreenDetails;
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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {


    private final ObjectMapper objectMapper;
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

        // Map<String, String> seatDefinitions = extractSeatDefinitions(show);
        ScreenDetails screen = movieServiceClient.getScreens(
            show.theaterId(),
            bearerToken
        ).stream()
            .filter(s -> s.id().equals(show.screenId()))
            .findFirst()
            .orElseThrow(() -> new BookingException(
                "Screen not found: " + show.screenId()
            ));

        Map<String, String> seatDefinitions = extractSeatDefinitions(screen.layout());

        if (show.availableSeats() < req.seatIds().size()) {
            throw new BookingException("Not enough seats available");
        }

        for (String seatId : req.seatIds()) {
            if (!seatDefinitions.containsKey(seatId)) {
                throw new BookingException("Invalid seat: " + seatId);
            }
        }

        String lockToken = seatLockService.lockSeats(req.showId(), userId, req.seatIds());

        List<SeatPriceDetail> pricing = new ArrayList<>();

        for (String seatId : req.seatIds()) {
            String seatType = seatDefinitions.get(seatId);
            BigDecimal price = movieServiceClient.getSeatPrice(
                req.showId(),
                seatType,
                bearerToken
            );

            pricing.add(new SeatPriceDetail(seatId, seatType, price));
        }

        log.info("Seats locked — showId={}, userId={}, seats={}",
            req.showId(), userId, req.seatIds());

        return new LockSeatsResponse(
            true,
            lockToken,
            seatLockTtlSeconds,
            req.seatIds(),
            pricing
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
        // if (bookingRepository.existsByUserIdAndShowIdAndStatusIn(
        //         userId, req.showId(),
        //         List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))) {
        //     throw new BookingException("You already have an active booking for this show");
        // }

        // 3. Fetch show snapshot for ticket denormalization
        ShowDetails show = movieServiceClient.getShowDetails(req.showId(), bearerToken);

        ScreenDetails screen = movieServiceClient.getScreens(
            show.theaterId(),
            bearerToken
        ).stream()
            .filter(s -> s.id().equals(show.screenId()))
            .findFirst()
            .orElseThrow(() -> new BookingException(
                "Screen not found: " + show.screenId()
            ));

        Map<String, String> seatDefinitions = extractSeatDefinitions(screen.layout());

        // 4. Build booked seats with pricing
        List<BookedSeat> bookedSeats = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (String seatId : req.seatIds()) {
            // String seatType = deriveSeatType(seatId, show);

            String seatType = seatDefinitions.get(seatId);

            if (seatType == null) {
                throw new BookingException("Invalid seat: " + seatId);
            }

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
        // List<String> allSeatIds = extractAllSeatIds(show);

        //
        ScreenDetails screen = movieServiceClient.getScreens(
                show.theaterId(),
                bearerToken
            ).stream()
                .filter(s -> s.id().equals(show.screenId()))
                .findFirst()
                .orElseThrow(() -> new BookingException(
                    "Screen not found: " + show.screenId()
                ));

        Map<String, String> seatDefinitions = extractSeatDefinitions(screen.layout());
        List<String> allSeatIds = new ArrayList<>(seatDefinitions.keySet());
        //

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

            // String seatType = deriveSeatType(seatId, show);
            String seatType = seatDefinitions.get(seatId);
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

    @Transactional(readOnly = true)
    public BookingResponse getBookingByRefForStaff(String bookingRef) {
        Booking booking = bookingRepository
            .findByBookingRef(bookingRef)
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

    // private Map<String, String> extractSeatDefinitions(Object screenLayout) {
    //     Map<String, String> seatDefinitions = new LinkedHashMap<>();

    //     if (screenLayout == null) {
    //         throw new BookingException("Screen layout is missing");
    //     }

    //     Object normalizedLayout = screenLayout;

    //     if (screenLayout instanceof String layoutJson) {
    //         try {
    //             normalizedLayout = objectMapper.readValue(layoutJson, Map.class);
    //         } catch (JsonProcessingException ex) {
    //             throw new BookingException("Invalid screen layout JSON");
    //         }
    //     }

    //     Map<?, ?> layout;

    //     try {
    //         layout = objectMapper.convertValue(normalizedLayout, Map.class);
    //     } catch (IllegalArgumentException ex) {
    //         throw new BookingException("Invalid screen layout");
    //     }

    //     Object rowsObject = layout.get("rows");

    //     if (!(rowsObject instanceof List<?> rows)) {
    //         throw new BookingException(
    //             "Invalid screen layout: 'rows' is missing or not an array"
    //         );
    //     }

    //     for (Object rowObject : rows) {
    //         if (!(rowObject instanceof Map<?, ?> row)) {
    //             continue;
    //         }

    //         Object labelObject = row.get("label");

    //         if (labelObject == null) {
    //             continue;
    //         }

    //         String rowLabel = String.valueOf(labelObject).trim();

    //         if (rowLabel.isEmpty()) {
    //             continue;
    //         }

    //         Object seatsObject = row.get("seats");

    //         if (!(seatsObject instanceof List<?> seats)) {
    //             continue;
    //         }

    //         for (Object seatObject : seats) {
    //             if (!(seatObject instanceof Map<?, ?> seat)) {
    //                 continue;
    //             }

    //             Object numberObject = seat.get("number");

    //             if (numberObject == null) {
    //                 continue;
    //             }

    //             String seatNumber = String.valueOf(numberObject).trim();

    //             if (seatNumber.isEmpty()) {
    //                 continue;
    //             }

    //             String seatId = rowLabel + seatNumber;

    //             Object typeObject = seat.get("type");

    //             String seatType = typeObject == null
    //                 ? "REGULAR"
    //                 : String.valueOf(typeObject).trim().toUpperCase();

    //             if (seatType.isEmpty()) {
    //                 seatType = "REGULAR";
    //             }

    //             seatDefinitions.put(seatId, seatType);
    //         }
    //     }

    //     if (seatDefinitions.isEmpty()) {
    //         throw new BookingException("Screen layout contains no seats");
    //     }

    //     return seatDefinitions;
    // }
    private Map<String, String> extractSeatDefinitions(Object screenLayout) {
        Map<String, String> seatDefinitions = new LinkedHashMap<>();

        if (screenLayout == null) {
            throw new BookingException("Screen layout is missing");
        }

        Object normalizedLayout = screenLayout;

        if (screenLayout instanceof String layoutJson) {
            try {
                normalizedLayout = objectMapper.readValue(layoutJson, Map.class);
            } catch (JsonProcessingException ex) {
                throw new BookingException("Invalid screen layout JSON");
            }
        }

        Map<?, ?> layout;

        try {
            layout = objectMapper.convertValue(normalizedLayout, Map.class);
        } catch (IllegalArgumentException ex) {
            throw new BookingException("Invalid screen layout");
        }

        Object rowsObject = layout.get("rows");

        if (!(rowsObject instanceof List<?> rows)) {
            throw new BookingException(
                "Invalid screen layout: 'rows' is missing or not an array"
            );
        }

        for (Object rowObject : rows) {

            if (!(rowObject instanceof Map<?, ?> row)) {
                continue;
            }

            String rowLabel = String.valueOf(row.get("label")).trim();

            if (rowLabel.isEmpty() || rowLabel.equals("null")) {
                continue;
            }

            Object seatsObject = row.get("seats");

            if (!(seatsObject instanceof List<?> seats)) {
                continue;
            }

            for (Object seatObject : seats) {

                if (!(seatObject instanceof Map<?, ?> seat)) {
                    continue;
                }

                Object numberObject = seat.get("number");

                if (numberObject == null) {
                    continue;
                }

                String seatNumber = String.valueOf(numberObject).trim();

                if (seatNumber.isEmpty()) {
                    continue;
                }

                String seatId = rowLabel + seatNumber;

                // IMPORTANT: read type from screen layout
                Object typeObject = seat.get("type");

                if (typeObject == null) {
                    throw new BookingException(
                        "Seat type is missing for seat: " + seatId
                    );
                }

                String seatType = String.valueOf(typeObject)
                    .trim()
                    .toUpperCase();

                // Only allow these three types
                if (!seatType.equals("REGULAR")
                        && !seatType.equals("PREMIUM")
                        && !seatType.equals("VIP")) {

                    throw new BookingException(
                        "Invalid seat type '" + seatType +
                        "' for seat: " + seatId
                    );
                }

                seatDefinitions.put(seatId, seatType);
            }
        }

        if (seatDefinitions.isEmpty()) {
            throw new BookingException("Screen layout contains no seats");
        }

        return seatDefinitions;
    }
}
