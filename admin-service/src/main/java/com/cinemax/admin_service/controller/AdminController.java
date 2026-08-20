package com.cinemax.admin_service.controller;

import java.io.StringWriter;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.admin_service.dto.response.DailyNewUsersResponse;
import com.cinemax.admin_service.dto.response.DailyRevenueResponse;
import com.cinemax.admin_service.dto.response.DashboardKpiResponse;
import com.cinemax.admin_service.dto.response.OccupancyByDayResponse;
import com.cinemax.admin_service.dto.response.PeakHourResponse;
import com.cinemax.admin_service.dto.response.RepeatBookingRateResponse;
import com.cinemax.admin_service.dto.response.ShowOccupancyResponse;
import com.cinemax.admin_service.dto.response.TheaterRevenueResponse;
import com.cinemax.admin_service.dto.response.TopMovieResponse;
import com.cinemax.admin_service.service.AdminAnalyticsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")     // All endpoints require ADMIN role
@RequiredArgsConstructor
@Tag(name = "Admin Analytics", description = "Dashboard KPIs, revenue, occupancy, and reporting")
public class AdminController {

    private final AdminAnalyticsService analyticsService;

    @SuppressWarnings("unused")
    private static final DateTimeFormat ISO = null;   // for doc only

    // ------------------------------------------------------------------ //
    //  Dashboard KPIs
    // ------------------------------------------------------------------ //

    @GetMapping("/dashboard/kpis")
    @Operation(summary = "Dashboard summary cards — revenue, bookings, users, cancellations")
    public ResponseEntity<DashboardKpiResponse> getKpis(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getDashboardKpis(from, to));
    }

    // ------------------------------------------------------------------ //
    //  Revenue
    // ------------------------------------------------------------------ //

    @GetMapping("/analytics/revenue/daily")
    @Operation(summary = "Daily revenue chart data for a date range")
    public ResponseEntity<List<DailyRevenueResponse>> getDailyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getDailyRevenue(from, to));
    }

    @GetMapping("/analytics/revenue/theaters")
    @Operation(summary = "Revenue breakdown by theater for a given month")
    public ResponseEntity<List<TheaterRevenueResponse>> getTheaterRevenue(
            @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().getYear()}")   int year,
            @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().getMonthValue()}") int month) {
        return ResponseEntity.ok(analyticsService.getRevenueByTheater(year, month));
    }

    // ------------------------------------------------------------------ //
    //  Occupancy
    // ------------------------------------------------------------------ //

    @GetMapping("/analytics/occupancy/shows")
    @Operation(summary = "Seat occupancy rate per show for a given date")
    public ResponseEntity<List<ShowOccupancyResponse>> getShowOccupancy(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(
            analyticsService.getOccupancyByShow(date != null ? date : LocalDate.now()));
    }

    @GetMapping("/analytics/occupancy/day-of-week")
    @Operation(summary = "Average occupancy % by day of week (last 30 days)")
    public ResponseEntity<List<OccupancyByDayResponse>> getOccupancyByDow() {
        return ResponseEntity.ok(analyticsService.getOccupancyByDayOfWeek());
    }

    // ------------------------------------------------------------------ //
    //  Movies
    // ------------------------------------------------------------------ //

    @GetMapping("/analytics/movies/top")
    @Operation(summary = "Top N movies by revenue")
    public ResponseEntity<List<TopMovieResponse>> getTopMovies(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(analyticsService.getTopMovies(from, to, limit));
    }

    // ------------------------------------------------------------------ //
    //  Peak hours
    // ------------------------------------------------------------------ //

    @GetMapping("/analytics/bookings/peak-hours")
    @Operation(summary = "Booking volume and revenue by hour of day")
    public ResponseEntity<List<PeakHourResponse>> getPeakHours(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getPeakBookingHours(from, to));
    }

    // ------------------------------------------------------------------ //
    //  User analytics
    // ------------------------------------------------------------------ //

    @GetMapping("/analytics/users/daily")
    @Operation(summary = "Daily new user registrations")
    public ResponseEntity<List<DailyNewUsersResponse>> getDailyUsers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getDailyNewUsers(from, to));
    }

    @GetMapping("/analytics/users/repeat-rate")
    @Operation(summary = "Repeat booking rate — users who booked more than once")
    public ResponseEntity<RepeatBookingRateResponse> getRepeatRate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getRepeatBookingRate(from, to));
    }

    // ------------------------------------------------------------------ //
    //  CSV export
    // ------------------------------------------------------------------ //

    @GetMapping("/reports/revenue/export")
    @Operation(summary = "Export daily revenue as CSV download")
    public ResponseEntity<byte[]> exportRevenueCsv(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        List<DailyRevenueResponse> data = analyticsService.getDailyRevenue(from, to);
        byte[] csv = toCsv(
            new String[]{"Date", "Revenue (INR)", "Booking Count"},
            data.stream().map(r -> new String[]{
                r.date(), r.revenue().toPlainString(), String.valueOf(r.bookingCount())
            }).toList()
        );

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"revenue_" + from + "_" + to + ".csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }

    @GetMapping("/reports/top-movies/export")
    @Operation(summary = "Export top movies as CSV download")
    public ResponseEntity<byte[]> exportTopMoviesCsv(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "20") int limit) {

        List<TopMovieResponse> data = analyticsService.getTopMovies(from, to, limit);
        byte[] csv = toCsv(
            new String[]{"Movie ID", "Title", "Revenue (INR)", "Bookings", "Seats Sold"},
            data.stream().map(r -> new String[]{
                r.movieId(), r.title(), r.revenue().toPlainString(),
                String.valueOf(r.totalBookings()), String.valueOf(r.seatsSold())
            }).toList()
        );

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"top_movies_" + from + "_" + to + ".csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }

    // ------------------------------------------------------------------ //
    //  CSV helper
    // ------------------------------------------------------------------ //

    private byte[] toCsv(String[] headers, List<String[]> rows) {
        StringWriter sw = new StringWriter();
        sw.write(String.join(",", headers));
        sw.write("\n");
        for (String[] row : rows) {
            sw.write(String.join(",", row));
            sw.write("\n");
        }
        return sw.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
}