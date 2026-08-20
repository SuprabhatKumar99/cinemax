package com.cinemax.admin_service.service;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.cinemax.admin_service.dto.response.DailyNewUsersResponse;
import com.cinemax.admin_service.dto.response.DailyRevenueResponse;
import com.cinemax.admin_service.dto.response.DashboardKpiResponse;
import com.cinemax.admin_service.dto.response.OccupancyByDayResponse;
import com.cinemax.admin_service.dto.response.PeakHourResponse;
import com.cinemax.admin_service.dto.response.RepeatBookingRateResponse;
import com.cinemax.admin_service.dto.response.ShowOccupancyResponse;
import com.cinemax.admin_service.dto.response.TheaterRevenueResponse;
import com.cinemax.admin_service.dto.response.TopMovieResponse;
import com.cinemax.admin_service.repository.AnalyticsRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAnalyticsService {

    private final AnalyticsRepository analyticsRepo;

    // ------------------------------------------------------------------ //
    //  Dashboard KPI summary
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-kpi", key = "#from + '-' + #to")
    public DashboardKpiResponse getDashboardKpis(LocalDate from, LocalDate to) {
        Map<String, Object> row = analyticsRepo.getDashboardKpis(from, to);
        return new DashboardKpiResponse(
            toBigDecimal(row.get("total_revenue")),
            toLong(row.get("total_bookings")),
            toLong(row.get("unique_users")),
            toBigDecimal(row.get("avg_booking_value")),
            toLong(row.get("total_seats_sold")),
            toLong(row.get("cancellations")),
            toBigDecimal(row.get("cancellation_rate"))
        );
    }

    // ------------------------------------------------------------------ //
    //  Revenue analytics
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-revenue-daily", key = "#from + '-' + #to")
    public List<DailyRevenueResponse> getDailyRevenue(LocalDate from, LocalDate to) {
        return analyticsRepo.getDailyRevenue(from, to).stream()
            .map(row -> new DailyRevenueResponse(
                row.get("date").toString(),
                toBigDecimal(row.get("revenue")),
                toLong(row.get("booking_count"))
            ))
            .collect(Collectors.toList());
    }

    @Cacheable(value = "admin-revenue-theater", key = "#year + '-' + #month")
    public List<TheaterRevenueResponse> getRevenueByTheater(int year, int month) {
        return analyticsRepo.getRevenueByTheater(year, month).stream()
            .map(row -> new TheaterRevenueResponse(
                row.get("theater_name").toString(),
                row.get("theater_city").toString(),
                toBigDecimal(row.get("revenue")),
                toLong(row.get("bookings")),
                toLong(row.get("seats_sold"))
            ))
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Occupancy analytics
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-occupancy-show", key = "#date")
    public List<ShowOccupancyResponse> getOccupancyByShow(LocalDate date) {
        return analyticsRepo.getOccupancyByShow(date).stream()
            .map(row -> new ShowOccupancyResponse(
                row.get("show_id").toString(),
                row.get("movie_title").toString(),
                row.get("show_date").toString(),
                toInt(row.get("total_seats")),
                toLong(row.get("booked_seats")),
                toBigDecimal(row.get("occupancy_pct"))
            ))
            .collect(Collectors.toList());
    }

    @Cacheable(value = "admin-occupancy-dow")
    public List<OccupancyByDayResponse> getOccupancyByDayOfWeek() {
        return analyticsRepo.getOccupancyByDayOfWeek().stream()
            .map(row -> new OccupancyByDayResponse(
                row.get("day_of_week").toString().trim(),
                toInt(row.get("dow_num")),
                toBigDecimal(row.get("avg_occupancy_pct"))
            ))
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Movie analytics
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-top-movies", key = "#from + '-' + #to + '-' + #limit")
    public List<TopMovieResponse> getTopMovies(LocalDate from, LocalDate to, int limit) {
        return analyticsRepo.getTopMoviesByRevenue(from, to, limit).stream()
            .map(row -> new TopMovieResponse(
                row.get("movie_id").toString(),
                row.get("title").toString(),
                row.get("poster_url") != null ? row.get("poster_url").toString() : null,
                toBigDecimal(row.get("revenue")),
                toLong(row.get("total_bookings")),
                toLong(row.get("seats_sold"))
            ))
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Peak hours
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-peak-hours", key = "#from + '-' + #to")
    public List<PeakHourResponse> getPeakBookingHours(LocalDate from, LocalDate to) {
        return analyticsRepo.getBookingsByHour(from, to).stream()
            .map(row -> new PeakHourResponse(
                toInt(row.get("hour")),
                toLong(row.get("booking_count")),
                toBigDecimal(row.get("revenue"))
            ))
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  User analytics
    // ------------------------------------------------------------------ //

    @Cacheable(value = "admin-users-daily", key = "#from + '-' + #to")
    public List<DailyNewUsersResponse> getDailyNewUsers(LocalDate from, LocalDate to) {
        return analyticsRepo.getDailyNewUsers(from, to).stream()
            .map(row -> new DailyNewUsersResponse(
                row.get("date").toString(),
                toLong(row.get("new_users"))
            ))
            .collect(Collectors.toList());
    }

    @Cacheable(value = "admin-repeat-rate", key = "#from + '-' + #to")
    public RepeatBookingRateResponse getRepeatBookingRate(LocalDate from, LocalDate to) {
        Map<String, Object> row = analyticsRepo.getRepeatBookingRate(from, to);
        return new RepeatBookingRateResponse(
            toLong(row.get("total_users")),
            toLong(row.get("repeat_users")),
            toBigDecimal(row.get("repeat_rate_pct"))
        );
    }

    // ------------------------------------------------------------------ //
    //  Type-safe conversion helpers (JDBC returns Object)
    // ------------------------------------------------------------------ //

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }

    private Long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }

    private Integer toInt(Object o) {
        if (o == null) return 0;
        if (o instanceof Integer i) return i;
        if (o instanceof Number n) return n.intValue();
        return Integer.parseInt(o.toString());
    }
}