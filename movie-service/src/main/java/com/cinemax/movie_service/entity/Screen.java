package com.cinemax.movie_service.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "screens", indexes = {
    @Index(name = "idx_screens_theater", columnList = "theater_id")
})
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Screen {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 50)
    private String name;            // e.g. "Screen 1", "IMAX Hall"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ScreenType type = ScreenType.STANDARD;

    @Column(name = "total_seats", nullable = false)
    private Integer totalSeats;

    /**
     * Seat layout stored as JSONB:
     * {
     *   "rows": [
     *     { "label": "A", "seats": [
     *         { "number": 1, "type": "REGULAR", "x": 0, "y": 0 }, ...
     *       ]
     *     }, ...
     *   ]
     * }
     * Stored as JSON so the booking service can render the grid without
     * extra round-trips and the schema stays flexible.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "layout", columnDefinition = "jsonb", nullable = false)
    private Object layout;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "theater_id", nullable = false)
    private Theater theater;

    @OneToMany(mappedBy = "screen", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @Builder.Default
    private List<Show> shows = new ArrayList<>();

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    public enum ScreenType { STANDARD, IMAX, DOLBY, FOUR_DX }
}
