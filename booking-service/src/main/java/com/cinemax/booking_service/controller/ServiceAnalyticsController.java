package com.cinemax.booking_service.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.booking_service.service.AdminAnalyticsService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/internal/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ServiceAnalyticsController {

    private final AdminAnalyticsService analyticsService;

    @GetMapping("/kpis")
    public ResponseEntity<AdminAnalyticsService.DashboardKpiPoint> kpis(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.kpis(from, to));
    }

    @GetMapping("/revenue/daily")
    public ResponseEntity<List<AdminAnalyticsService.DailyRevenuePoint>> dailyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.dailyRevenue(from, to));
    }

    @GetMapping("/revenue/theaters")
    public ResponseEntity<List<AdminAnalyticsService.TheaterRevenuePoint>> theaterRevenue(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(analyticsService.theaterRevenue(year, month));
    }

    @GetMapping("/bookings/peak-hours")
    public ResponseEntity<List<AdminAnalyticsService.PeakHourPoint>> peakHours(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.peakHours(from, to));
    }

    @GetMapping("/movies/top")
    public ResponseEntity<List<AdminAnalyticsService.TopMoviePoint>> topMovies(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(analyticsService.topMovies(from, to, limit));
    }

    @GetMapping("/occupancy")
    public ResponseEntity<List<AdminAnalyticsService.OccupancyPoint>> occupancy(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.occupancy(from, to));
    }

    @GetMapping("/users/repeat-rate")
    public ResponseEntity<AdminAnalyticsService.RepeatRatePoint> repeatRate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.repeatRate(from, to));
    }
}
