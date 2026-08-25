package com.cinemax.movie_service.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cinemax.movie_service.entity.Show;

public interface ShowRepository extends JpaRepository<Show, UUID> {

    /**
     * Find all shows for a given movie in a given city, ordered soonest first.
     * Used for the "book now" flow: user picks movie → select city → shows list.
     */
    @Query("""
        SELECT s FROM Show s
        JOIN s.screen sc
        JOIN sc.theater t
        WHERE s.movie.id   = :movieId
          AND t.city        = :city
          AND s.startTime  >= :from
          AND s.status      IN ('SCHEDULED', 'OPEN')
        ORDER BY s.startTime ASC
        """)
    List<Show> findAvailableShowsForMovieInCity(
        @Param("movieId") UUID movieId,
        @Param("city")    String city,
        @Param("from")    LocalDateTime from
    );

    @Query("""
        SELECT DISTINCT t.city
        FROM Show s
        JOIN s.screen sc
        JOIN sc.theater t
        WHERE s.movie.id = :movieId
          AND s.startTime >= :from
          AND s.status IN ('SCHEDULED', 'OPEN')
          AND t.active = true
        ORDER BY t.city ASC
        """)
    List<String> findAvailableCitiesForMovie(
        @Param("movieId") UUID movieId,
        @Param("from") LocalDateTime from
    );

    /**
     * Find all shows on a given screen within a time window —
     * used to prevent double-scheduling.
     */
    @Query("""
        SELECT s FROM Show s
        WHERE s.screen.id   = :screenId
          AND s.status      NOT IN ('CANCELLED', 'COMPLETED')
          AND s.startTime   < :windowEnd
          AND s.endTime     > :windowStart
        """)
    List<Show> findConflictingShows(
        @Param("screenId")    UUID screenId,
        @Param("windowStart") LocalDateTime windowStart,
        @Param("windowEnd")   LocalDateTime windowEnd
    );

    Page<Show> findByScreenTheaterId(UUID theaterId, Pageable pageable);

    List<Show> findByStartTimeBetween(LocalDateTime from, LocalDateTime to);
}

