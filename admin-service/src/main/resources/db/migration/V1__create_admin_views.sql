-- V1__create_admin_analytics_views.sql
-- Read-only analytics helpers for the Admin Service.
-- These views sit on top of the booking DB tables and simplify
-- the analytics queries in AnalyticsRepository.

-- ─── show_analytics_view ─────────────────────────────────────────────────────
-- Denormalised view joining shows → screens → theaters.
-- Used by theater-revenue and occupancy queries to avoid repeated joins.

CREATE OR REPLACE VIEW show_analytics_view AS
SELECT
    sh.id                   AS show_id,
    sh.movie_id,
    sh.start_time,
    sh.status               AS show_status,
    sc.id                   AS screen_id,
    sc.name                 AS screen_name,
    sc.total_seats,
    t.id                    AS theater_id,
    t.name                  AS theater_name,
    t.city                  AS theater_city,
    t.locality              AS theater_locality
FROM shows sh
JOIN screens  sc ON sc.id = sh.screen_id
JOIN theaters t  ON t.id  = sc.theater_id;

-- ─── daily_booking_summary ────────────────────────────────────────────────────
-- Pre-aggregated daily summary — useful for fast dashboard card queries
-- without scanning the full bookings table every time.
-- Refresh materialised view nightly in prod via pg_cron.

CREATE MATERIALIZED VIEW IF NOT EXISTS daily_booking_summary AS
SELECT
    DATE(b.created_at AT TIME ZONE 'Asia/Kolkata')                          AS booking_date,
    COUNT(*)                                                                  AS total_bookings,
    COUNT(CASE WHEN b.status = 'CONFIRMED'  THEN 1 END)                      AS confirmed_bookings,
    COUNT(CASE WHEN b.status = 'CANCELLED'  THEN 1 END)                      AS cancelled_bookings,
    COUNT(CASE WHEN b.status = 'EXPIRED'    THEN 1 END)                      AS expired_bookings,
    COALESCE(SUM(CASE WHEN b.status = 'CONFIRMED'
        THEN b.total_amount + COALESCE(b.convenience_fee, 0) END), 0)        AS confirmed_revenue,
    COUNT(DISTINCT CASE WHEN b.status = 'CONFIRMED' THEN b.user_id END)      AS unique_paying_users
FROM bookings b
GROUP BY 1
ORDER BY 1;

CREATE UNIQUE INDEX IF NOT EXISTS idx_daily_summary_date
    ON daily_booking_summary (booking_date);

-- ─── Refresh function (call from pg_cron: '0 2 * * *') ───────────────────────
CREATE OR REPLACE FUNCTION refresh_analytics_views()
RETURNS void AS $$
BEGIN
    REFRESH MATERIALIZED VIEW CONCURRENTLY daily_booking_summary;
END;
$$ LANGUAGE plpgsql;