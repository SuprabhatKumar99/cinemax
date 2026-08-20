package com.cinemax.booking_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cinemax.booking_service.entity.BookedSeat;

public interface BookedSeatRepository extends JpaRepository<BookedSeat, UUID> {

    List<BookedSeat> findByBookingId(UUID bookingId);

    /**
     * Returns seat IDs that are confirmed-booked for a show.
     * Used by seat availability to mark seats as BOOKED (not just LOCKED).
     */
    @Query("""
        SELECT bs.seatId FROM BookedSeat bs
        JOIN bs.booking b
        WHERE bs.showId = :showId
          AND b.status  = 'CONFIRMED'
        """)
    List<String> findConfirmedSeatIdsByShowId(@Param("showId") UUID showId);
}
