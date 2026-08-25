package com.cinemax.booking_service.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.booking_service.entity.Booking;
import com.cinemax.booking_service.entity.BookedSeat;
import com.cinemax.booking_service.entity.enums.BookingStatus;
import com.cinemax.booking_service.repository.BookingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAnalyticsService {

    private static final ZoneId ZONE = ZoneId.systemDefault();
    private final BookingRepository bookingRepository;

    public DashboardKpiPoint kpis(LocalDate from, LocalDate to) {
        List<Booking> bookings = bookings(from, to);
        List<Booking> confirmed = confirmed(bookings);
        BigDecimal revenue = confirmed.stream().map(Booking::getTotalAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long seats = confirmed.stream().mapToLong(b -> b.getSeats() == null ? 0 : b.getSeats().size()).sum();
        long uniqueUsers = confirmed.stream().map(Booking::getUserId).filter(Objects::nonNull).distinct().count();
        long cancellations = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();
        BigDecimal avg = confirmed.isEmpty() ? BigDecimal.ZERO : revenue.divide(BigDecimal.valueOf(confirmed.size()), 2, RoundingMode.HALF_UP);
        BigDecimal cancellationRate = bookings.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(cancellations * 100.0 / bookings.size()).setScale(2, RoundingMode.HALF_UP);
        return new DashboardKpiPoint(revenue, confirmed.size(), uniqueUsers, avg, seats, cancellations, cancellationRate);
    }

    public List<DailyRevenuePoint> dailyRevenue(LocalDate from, LocalDate to) {
        return confirmed(bookings(from, to)).stream()
                .collect(Collectors.groupingBy(b -> localDate(b.getCreatedAt()), Collectors.toList()))
                .entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new DailyRevenuePoint(e.getKey().toString(),
                        e.getValue().stream().map(Booking::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                        e.getValue().size()))
                .toList();
    }

    public List<TheaterRevenuePoint> theaterRevenue(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        List<Booking> confirmed = confirmed(bookings(ym.atDay(1), ym.atEndOfMonth()));
        return confirmed.stream()
                .collect(Collectors.groupingBy(b -> {
                    var s = b.getShowSnapshot();
                    return new TheaterKey(s == null ? "Unknown" : s.getTheaterName(), s == null ? "Unknown" : s.getTheaterCity());
                }))
                .entrySet().stream()
                .map(e -> new TheaterRevenuePoint(
                        e.getKey().name(), e.getKey().city(),
                        e.getValue().stream().map(Booking::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                        e.getValue().size(),
                        e.getValue().stream().mapToLong(b -> b.getSeats() == null ? 0 : b.getSeats().size()).sum()))
                .sorted(Comparator.comparing(TheaterRevenuePoint::revenue).reversed())
                .toList();
    }

    public List<PeakHourPoint> peakHours(LocalDate from, LocalDate to) {
        return confirmed(bookings(from, to)).stream()
                .collect(Collectors.groupingBy(b -> hour(b.getCreatedAt()), Collectors.toList()))
                .entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new PeakHourPoint(e.getKey(), e.getValue().size(),
                        e.getValue().stream().map(Booking::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)))
                .toList();
    }

    public List<TopMoviePoint> topMovies(LocalDate from, LocalDate to, int limit) {
        Map<MovieKey, List<Booking>> grouped = confirmed(bookings(from, to)).stream()
                .collect(Collectors.groupingBy(b -> {
                    var s = b.getShowSnapshot();
                    return new MovieKey(
                            s == null || s.getMovieId() == null ? b.getShowId().toString() : s.getMovieId().toString(),
                            s == null ? "Unknown" : s.getMovieTitle(),
                            s == null ? null : s.getMoviePosterUrl());
                }));
        return grouped.entrySet().stream()
                .map(e -> new TopMoviePoint(e.getKey().id(), e.getKey().title(), e.getKey().posterUrl(),
                        e.getValue().stream().map(Booking::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                        e.getValue().size(),
                        e.getValue().stream().mapToLong(b -> b.getSeats() == null ? 0 : b.getSeats().size()).sum()))
                .sorted(Comparator.comparing(TopMoviePoint::revenue).reversed())
                .limit(Math.max(1, limit))
                .toList();
    }

    public List<OccupancyPoint> occupancy(LocalDate from, LocalDate to) {
        return confirmed(bookings(from, to)).stream()
                .collect(Collectors.groupingBy(Booking::getShowId, Collectors.toList()))
                .entrySet().stream()
                .map(e -> new OccupancyPoint(e.getKey().toString(),
                        e.getValue().stream().map(Booking::getCreatedAt).filter(Objects::nonNull).min(Comparator.naturalOrder())
                                .map(this::localDate).map(LocalDate::toString).orElse(null),
                        e.getValue().stream().mapToLong(b -> b.getSeats() == null ? 0 : b.getSeats().size()).sum()))
                .toList();
    }

    public RepeatRatePoint repeatRate(LocalDate from, LocalDate to) {
        Map<UUID, Long> counts = confirmed(bookings(from, to)).stream()
                .collect(Collectors.groupingBy(Booking::getUserId, Collectors.counting()));
        long repeat = counts.values().stream().filter(v -> v > 1).count();
        BigDecimal pct = counts.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(repeat * 100.0 / counts.size()).setScale(2, RoundingMode.HALF_UP);
        return new RepeatRatePoint(counts.size(), repeat, pct);
    }

    private List<Booking> bookings(LocalDate from, LocalDate to) {
        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
        return bookingRepository.findByCreatedAtBetween(start, end);
    }

    private List<Booking> confirmed(List<Booking> bookings) {
        return bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).toList();
    }

    private LocalDate localDate(Instant value) {
        return value.atZone(ZONE).toLocalDate();
    }

    private int hour(Instant value) {
        return value.atZone(ZONE).getHour();
    }

    public record DailyRevenuePoint(String date, BigDecimal revenue, long bookingCount) {}
    public record TheaterRevenuePoint(String theaterName, String theaterCity, BigDecimal revenue, long bookings, long seatsSold) {}
    public record PeakHourPoint(int hour, long bookingCount, BigDecimal revenue) {}
    public record DashboardKpiPoint(BigDecimal totalRevenue, long totalBookings, long uniqueUsers,
                                    BigDecimal avgBookingValue, long totalSeatsSold, long cancellations,
                                    BigDecimal cancellationRate) {}
    public record TopMoviePoint(String movieId, String title, String posterUrl, BigDecimal revenue,
                                long totalBookings, long seatsSold) {}
    public record OccupancyPoint(String showId, String showDate, long bookedSeats) {}
    public record RepeatRatePoint(long totalUsers, long repeatUsers, BigDecimal repeatRatePct) {}
    private record TheaterKey(String name, String city) {}
    private record MovieKey(String id, String title, String posterUrl) {}
}
