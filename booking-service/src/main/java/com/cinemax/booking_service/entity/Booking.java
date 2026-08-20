package com.cinemax.booking_service.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.cinemax.booking_service.dto.ShowSnapshot;
import com.cinemax.booking_service.entity.enums.BookingStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// ─── Booking ──────────────────────────────────────────────────────────────────

@Entity
@Table(name = "bookings", indexes = {
    @Index(name = "idx_bookings_user",    columnList = "user_id"),
    @Index(name = "idx_bookings_show",    columnList = "show_id"),
    @Index(name = "idx_bookings_status",  columnList = "status"),
    @Index(name = "idx_bookings_ref",     columnList = "booking_ref", unique = true)
})
@Getter 
@Setter 
@Builder
@NoArgsConstructor 
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_ref", nullable = false, unique = true, length = 12)
    private String bookingRef;          // e.g. CX-A3F9K2 — shown on ticket

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "show_id", nullable = false)
    private UUID showId;

    // Denormalized show snapshot — so ticket is self-contained even if show changes
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "show_snapshot", columnDefinition = "jsonb", nullable = false)
    private ShowSnapshot showSnapshot;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL,
               orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<BookedSeat> seats = new ArrayList<>();

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "convenience_fee", precision = 10, scale = 2)
    private BigDecimal convenienceFee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "qr_code_url")
    private String qrCodeUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;          // bookingCreatedAt + seat lock TTL

    @PreUpdate void onUpdate() { this.updatedAt = Instant.now(); }

    

   
}
