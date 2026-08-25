package com.cinemax.booking_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.cinemax.booking_service.entity.Booking;
import com.cinemax.booking_service.entity.enums.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Page<Booking> findByUserId(UUID userId, Pageable pageable);

    Optional<Booking> findByIdAndUserId(UUID id, UUID userId);

    Optional<Booking> findByBookingRefAndUserId(String bookingRef, UUID userId);

    Optional<Booking> findByBookingRef(String bookingRef);

    boolean existsByUserIdAndShowIdAndStatusIn(UUID userId, UUID showId, List<BookingStatus> statuses);

    // Used by expiry scheduler
    @Query("""
        SELECT b FROM Booking b
        WHERE b.status = 'PENDING'
          AND b.expiresAt < CURRENT_TIMESTAMP
        """)
    List<Booking> findExpiredPendingBookings();

    List<Booking> findByCreatedAtBetween(Instant from, Instant to);
}
