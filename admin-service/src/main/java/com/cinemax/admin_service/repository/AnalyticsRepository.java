package com.cinemax.admin_service.repository;


import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * All analytics queries run directly against the read-replica
 * (or the main DB in dev) using NamedParameterJdbcTemplate for
 * maximum query flexibility without ORM overhead.
 *
 * In production these queries hit the read replica to avoid
 * impacting the transactional workload.
 */
@Repository
public class AnalyticsRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AnalyticsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ //
    //  Revenue analytics
    // ------------------------------------------------------------------ //

    /**
     * Daily revenue for a date range. Returns rows: { date, revenue, booking_count }.
     */
    public List<Map<String, Object>> getDailyRevenue(LocalDate from, LocalDate to) {
        String sql = """
            SELECT
                DATE(b.created_at AT TIME ZONE 'Asia/Kolkata') AS date,
                COALESCE(SUM(b.total_amount + COALESCE(b.convenience_fee, 0)), 0) AS revenue,
                COUNT(*)                                        AS booking_count
            FROM bookings b
            WHERE b.status     = 'CONFIRMED'
              AND b.created_at >= :from::date
              AND b.created_at <  :to::date + INTERVAL '1 day'
            GROUP BY 1
            ORDER BY 1
            """;
        return jdbc.queryForList(sql, new MapSqlParameterSource()
            .addValue("from", from)
            .addValue("to",   to));
    }

    /**
     * Revenue grouped by theater for a given month.
     */
    public List<Map<String, Object>> getRevenueByTheater(int year, int month) {
        String sql = """
            SELECT
                s.theater_name,
                s.theater_city,
                COALESCE(SUM(b.total_amount + COALESCE(b.convenience_fee, 0)), 0) AS revenue,
                COUNT(b.id)                         AS bookings,
                SUM(CARDINALITY(b.seat_ids))        AS seats_sold
            FROM bookings b
            JOIN show_analytics_view s ON s.show_id = b.show_id
            WHERE b.status        = 'CONFIRMED'
              AND EXTRACT(YEAR  FROM b.created_at) = :year
              AND EXTRACT(MONTH FROM b.created_at) = :month
            GROUP BY s.theater_name, s.theater_city
            ORDER BY revenue DESC
            """;
        return jdbc.queryForList(sql, new MapSqlParameterSource()
            .addValue("year",  year)
            .addValue("month", month));
    }

    // ------------------------------------------------------------------ //
    //  Occupancy analytics
    // ------------------------------------------------------------------ //

    /**
     * Seat occupancy rate per show. Returns: { show_id, movie_title, date,
     * total_seats, booked_seats, occupancy_pct }.
     */
    public List<Map<String, Object>> getOccupancyByShow(LocalDate date) {
        String sql = """
            SELECT
                sh.id                                                AS show_id,
                m.title                                              AS movie_title,
                sh.start_time::date                                  AS show_date,
                sc.total_seats,
                COUNT(bs.id)                                         AS booked_seats,
                ROUND(COUNT(bs.id) * 100.0 / sc.total_seats, 1)     AS occupancy_pct
            FROM shows sh
            JOIN movies  m  ON m.id  = sh.movie_id
            JOIN screens sc ON sc.id = sh.screen_id
            LEFT JOIN booked_seats bs ON bs.show_id = sh.id
                LEFT JOIN bookings b ON b.id = bs.booking_id AND b.status = 'CONFIRMED'
            WHERE sh.start_time::date = :date
            GROUP BY sh.id, m.title, sh.start_time, sc.total_seats
            ORDER BY occupancy_pct DESC
            """;
        return jdbc.queryForList(sql,
            new MapSqlParameterSource("date", date));
    }

    /**
     * Average occupancy % by day of week — reveals weekend vs weekday patterns.
     */
    public List<Map<String, Object>> getOccupancyByDayOfWeek() {
        String sql = """
            SELECT
                TO_CHAR(sh.start_time, 'Day')                        AS day_of_week,
                EXTRACT(DOW FROM sh.start_time)                      AS dow_num,
                ROUND(AVG(occupancy.pct), 1)                         AS avg_occupancy_pct
            FROM shows sh
            JOIN screens sc ON sc.id = sh.screen_id
            JOIN LATERAL (
                SELECT ROUND(COUNT(bs.id) * 100.0 / NULLIF(sc.total_seats, 0), 1) AS pct
                FROM booked_seats bs
                JOIN bookings b ON b.id = bs.booking_id AND b.status = 'CONFIRMED'
                WHERE bs.show_id = sh.id
            ) occupancy ON TRUE
            WHERE sh.status NOT IN ('CANCELLED')
              AND sh.start_time >= NOW() - INTERVAL '30 days'
            GROUP BY 1, 2
            ORDER BY 2
            """;
        return jdbc.queryForList(sql, Map.of());
    }

    // ------------------------------------------------------------------ //
    //  Movie analytics
    // ------------------------------------------------------------------ //

    /**
     * Top N movies by revenue in a date range.
     */
    public List<Map<String, Object>> getTopMoviesByRevenue(LocalDate from, LocalDate to, int limit) {
        String sql = """
            SELECT
                m.id                                                     AS movie_id,
                m.title,
                m.poster_url,
                COALESCE(SUM(b.total_amount + COALESCE(b.convenience_fee, 0)), 0) AS revenue,
                COUNT(DISTINCT b.id)                                     AS total_bookings,
                SUM(CARDINALITY(
                    ARRAY(SELECT seat_id FROM booked_seats WHERE booking_id = b.id)
                ))                                                       AS seats_sold
            FROM movies m
            JOIN shows sh  ON sh.movie_id = m.id
            JOIN bookings b ON b.show_id  = sh.id AND b.status = 'CONFIRMED'
            WHERE b.created_at >= :from::date
              AND b.created_at <  :to::date + INTERVAL '1 day'
            GROUP BY m.id, m.title, m.poster_url
            ORDER BY revenue DESC
            LIMIT :limit
            """;
        return jdbc.queryForList(sql, new MapSqlParameterSource()
            .addValue("from",  from)
            .addValue("to",    to)
            .addValue("limit", limit));
    }

    // ------------------------------------------------------------------ //
    //  Peak booking hours
    // ------------------------------------------------------------------ //

    /**
     * Booking volume by hour of day — used for capacity planning.
     */
    public List<Map<String, Object>> getBookingsByHour(LocalDate from, LocalDate to) {
        String sql = """
            SELECT
                EXTRACT(HOUR FROM b.created_at AT TIME ZONE 'Asia/Kolkata') AS hour,
                COUNT(*)                                                      AS booking_count,
                COALESCE(SUM(b.total_amount + COALESCE(b.convenience_fee, 0)), 0) AS revenue
            FROM bookings b
            WHERE b.status     = 'CONFIRMED'
              AND b.created_at >= :from::date
              AND b.created_at <  :to::date + INTERVAL '1 day'
            GROUP BY 1
            ORDER BY 1
            """;
        return jdbc.queryForList(sql, new MapSqlParameterSource()
            .addValue("from", from)
            .addValue("to",   to));
    }

    // ------------------------------------------------------------------ //
    //  KPI summary (single row for dashboard cards)
    // ------------------------------------------------------------------ //

    public Map<String, Object> getDashboardKpis(LocalDate from, LocalDate to) {
        String sql = """
            SELECT
                COALESCE(SUM(b.total_amount + COALESCE(b.convenience_fee, 0)), 0)  AS total_revenue,
                COUNT(DISTINCT b.id)                                                 AS total_bookings,
                COUNT(DISTINCT b.user_id)                                            AS unique_users,
                ROUND(AVG(b.total_amount), 2)                                        AS avg_booking_value,
                SUM((SELECT COUNT(*) FROM booked_seats WHERE booking_id = b.id))     AS total_seats_sold,
                COUNT(CASE WHEN b.status = 'CANCELLED' THEN 1 END)                  AS cancellations,
                ROUND(
                    COUNT(CASE WHEN b.status = 'CANCELLED' THEN 1 END) * 100.0
                    / NULLIF(COUNT(*), 0), 1
                )                                                                    AS cancellation_rate
            FROM bookings b
            WHERE b.created_at >= :from::date
              AND b.created_at <  :to::date + INTERVAL '1 day'
            """;
        return jdbc.queryForMap(sql, new MapSqlParameterSource()
            .addValue("from", from)
            .addValue("to",   to));
    }

    // ------------------------------------------------------------------ //
    //  User analytics
    // ------------------------------------------------------------------ //

    /**
     * New user registrations per day.
     */
    public List<Map<String, Object>> getDailyNewUsers(LocalDate from, LocalDate to) {
        String sql = """
            SELECT
                DATE(created_at AT TIME ZONE 'Asia/Kolkata') AS date,
                COUNT(*)                                      AS new_users
            FROM users
            WHERE created_at >= :from::date
              AND created_at <  :to::date + INTERVAL '1 day'
            GROUP BY 1
            ORDER BY 1
            """;
        return jdbc.queryForList(sql, new MapSqlParameterSource()
            .addValue("from", from)
            .addValue("to",   to));
    }

    /**
     * Repeat booking rate — users who booked more than once.
     */
    public Map<String, Object> getRepeatBookingRate(LocalDate from, LocalDate to) {
        String sql = """
            WITH user_booking_counts AS (
                SELECT user_id, COUNT(*) AS booking_count
                FROM bookings
                WHERE status = 'CONFIRMED'
                  AND created_at >= :from::date
                  AND created_at < :to::date + INTERVAL '1 day'
                GROUP BY user_id
            )
            SELECT
                COUNT(*)                                         AS total_users,
                COUNT(CASE WHEN booking_count > 1 THEN 1 END)   AS repeat_users,
                ROUND(COUNT(CASE WHEN booking_count > 1 THEN 1 END) * 100.0
                    / NULLIF(COUNT(*), 0), 1)                    AS repeat_rate_pct
            FROM user_booking_counts
            """;
        return jdbc.queryForMap(sql, new MapSqlParameterSource()
            .addValue("from", from)
            .addValue("to",   to));
    }
}