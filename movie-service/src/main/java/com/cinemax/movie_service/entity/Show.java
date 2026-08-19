package com.cinemax.movie_service.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "shows", indexes = {
    @Index(name = "idx_shows_movie",       columnList = "movie_id"),
    @Index(name = "idx_shows_screen",      columnList = "screen_id"),
    @Index(name = "idx_shows_start_time",  columnList = "start_time"),
    @Index(name = "idx_shows_status",      columnList = "status")
})
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "language", length = 30)
    private String language;

    @Column(name = "subtitle_language", length = 30)
    private String subtitleLanguage;

    /**
     * Pricing map by seat type: { "REGULAR": 180.00, "PREMIUM": 280.00, "VIP": 450.00 }
     * Weekend/holiday multiplier applied at booking time.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "pricing", columnDefinition = "jsonb", nullable = false)
    private Map<String, BigDecimal> pricing;

    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ShowStatus status = ShowStatus.SCHEDULED;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate void onUpdate() { this.updatedAt = Instant.now(); }

    public enum ShowStatus { SCHEDULED, OPEN, HOUSEFULL, CANCELLED, COMPLETED }
}
