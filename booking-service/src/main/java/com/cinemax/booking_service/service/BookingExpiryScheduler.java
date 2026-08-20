package com.cinemax.booking_service.service;

import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.booking_service.entity.BookedSeat;
import com.cinemax.booking_service.entity.Booking;
import com.cinemax.booking_service.entity.enums.BookingStatus;
import com.cinemax.booking_service.repository.BookingRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Runs every 60 seconds to expire PENDING bookings whose seat-lock TTL has elapsed.
 *
 * Flow:
 *   1. Query bookings WHERE status = PENDING AND expires_at < NOW()
 *   2. Mark each as EXPIRED
 *   3. Release seats from Redis (belt-and-suspenders — Redis TTL already expired,
 *      but explicit delete ensures no stale keys if Redis was restarted)
 *   4. Publish seat.released event so the Movie Service can update availableSeats
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingExpiryScheduler {

    private final BookingRepository   bookingRepository;
    private final SeatLockService     seatLockService;
    private final KafkaEventPublisher eventPublisher;

    @Scheduled(fixedDelay = 60_000)   // every 60 seconds
    @Transactional
    public void expireStaleBookings() {
        List<Booking> expired = bookingRepository.findExpiredPendingBookings();
        if (expired.isEmpty()) return;

        log.info("Expiring {} stale pending bookings", expired.size());

        for (Booking booking : expired) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);

            List<String> seatIds = booking.getSeats()
                .stream().map(BookedSeat::getSeatId).toList();

            // Best-effort Redis cleanup — already TTL'd, but no harm in deleting again
            seatLockService.releaseSeats(booking.getShowId(), seatIds);

            eventPublisher.publishSeatReleased(new KafkaEventPublisher.SeatReleasedEvent(
                booking.getShowId(), seatIds, "BOOKING_EXPIRED", Instant.now()
            ));

            log.info("Booking expired — id={}, ref={}", booking.getId(), booking.getBookingRef());
        }
    }
}
