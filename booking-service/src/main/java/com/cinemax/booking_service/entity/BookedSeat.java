package com.cinemax.booking_service.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// ─── BookedSeat ───────────────────────────────────────────────────────────────

@Entity
@Table(name = "booked_seats", indexes = {
    @Index(name = "idx_booked_seat_show",    columnList = "show_id, seat_id", unique = true),
    @Index(name = "idx_booked_seat_booking", columnList = "booking_id")
})
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class BookedSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "show_id", nullable = false)
    private UUID showId;

    @Column(name = "seat_id", nullable = false, length = 10)
    private String seatId;              // e.g. "A1", "B12", "VIP-3"

    @Column(name = "seat_type", nullable = false, length = 20)
    private String seatType;            // REGULAR, PREMIUM, VIP

    @Column(name = "row_label", length = 5)
    private String rowLabel;            // "A", "B" ...

    @Column(name = "seat_number")
    private Integer seatNumber;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;           // final price (after multiplier)
}
