package com.cinemax.admin_service.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.cinemax.admin_service.client.ServiceAnalyticsClient;
import com.cinemax.admin_service.client.dto.AuthAnalyticsDto.DailyNewUsersPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.DailyRevenuePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.DashboardKpiPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.OccupancyPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.PeakHourPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.RepeatRatePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.TheaterRevenuePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.TopMoviePoint;
import com.cinemax.admin_service.client.dto.MovieAnalyticsDto.ShowMetaPoint;
import com.cinemax.admin_service.dto.response.DailyNewUsersResponse;
import com.cinemax.admin_service.dto.response.DailyRevenueResponse;
import com.cinemax.admin_service.dto.response.DashboardKpiResponse;
import com.cinemax.admin_service.dto.response.OccupancyByDayResponse;
import com.cinemax.admin_service.dto.response.PeakHourResponse;
import com.cinemax.admin_service.dto.response.RepeatBookingRateResponse;
import com.cinemax.admin_service.dto.response.ShowOccupancyResponse;
import com.cinemax.admin_service.dto.response.TheaterRevenueResponse;
import com.cinemax.admin_service.dto.response.TopMovieResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private final ServiceAnalyticsClient client;


    // =========================================================
    // DASHBOARD KPI
    // =========================================================

    public DashboardKpiResponse getDashboardKpis(
            LocalDate from,
            LocalDate to) {

        DashboardKpiPoint row =
                client.bookingKpis(from, to);

        return new DashboardKpiResponse(
                bd(row.totalRevenue()),
                row.totalBookings(),
                row.uniqueUsers(),
                bd(row.avgBookingValue()),
                row.totalSeatsSold(),
                row.cancellations(),
                bd(row.cancellationRate())
        );
    }


    // =========================================================
    // DAILY REVENUE
    // =========================================================

    public List<DailyRevenueResponse> getDailyRevenue(
            LocalDate from,
            LocalDate to) {

        return client.dailyRevenue(from, to)
                .stream()
                .map(r ->
                        new DailyRevenueResponse(
                                r.date(),
                                bd(r.revenue()),
                                r.bookingCount()
                        )
                )
                .toList();
    }


    // =========================================================
    // THEATER REVENUE
    // =========================================================


    public List<TheaterRevenueResponse> getRevenueByTheater(
            int year,
            int month) {

        return client.theaterRevenue(year, month)
                .stream()
                .map(r ->
                        new TheaterRevenueResponse(
                                r.theaterName(),
                                r.theaterCity(),
                                bd(r.revenue()),
                                r.bookings(),
                                r.seatsSold()
                        )
                )
                .toList();
    }


    // =========================================================
    // OCCUPANCY BY SHOW
    // =========================================================


    public List<ShowOccupancyResponse> getOccupancyByShow(
            LocalDate date) {

        List<ShowMetaPoint> shows =
                client.showMeta(date, date);

        Map<String, OccupancyPoint> bookings =
                client.occupancy(date, date)
                        .stream()
                        .collect(Collectors.toMap(
                                OccupancyPoint::showId,
                                Function.identity(),
                                (a, b) -> a
                        ));

        return shows.stream()
                .filter(s ->
                        !"CANCELLED".equalsIgnoreCase(s.status())
                )
                .map(s -> {

                    OccupancyPoint occupancy =
                            bookings.get(s.showId());

                    long booked =
                            occupancy != null
                                    ? occupancy.bookedSeats()
                                    : 0L;

                    BigDecimal percentage;

                    if (s.totalSeats() <= 0) {
                        percentage = BigDecimal.ZERO;
                    } else {
                        percentage =
                                BigDecimal.valueOf(
                                        booked * 100.0
                                                / s.totalSeats()
                                ).setScale(
                                        1,
                                        RoundingMode.HALF_UP
                                );
                    }

                    return new ShowOccupancyResponse(
                            s.showId(),
                            s.movieTitle(),
                            date.toString(),
                            s.totalSeats(),
                            booked,
                            percentage
                    );
                })
                .sorted(
                        Comparator.comparing(
                                ShowOccupancyResponse::occupancyPct
                        ).reversed()
                )
                .toList();
    }


    // =========================================================
    // OCCUPANCY BY DAY OF WEEK
    // =========================================================


    public List<OccupancyByDayResponse> getOccupancyByDayOfWeek() {

        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(29);

        List<ShowMetaPoint> shows =
                client.showMeta(from, to);

        Map<String, OccupancyPoint> bookings =
                client.occupancy(from, to)
                        .stream()
                        .collect(Collectors.toMap(
                                OccupancyPoint::showId,
                                Function.identity(),
                                (a, b) -> a
                        ));

        return shows.stream()
                .filter(s ->
                        !"CANCELLED".equalsIgnoreCase(s.status())
                )
                .map(s -> {

                    LocalDate date =
                            LocalDateTime
                                    .parse(s.startTime())
                                    .toLocalDate();

                    OccupancyPoint occupancy =
                            bookings.get(s.showId());

                    long booked =
                            occupancy != null
                                    ? occupancy.bookedSeats()
                                    : 0L;

                    double percentage =
                            s.totalSeats() <= 0
                                    ? 0.0
                                    : booked * 100.0
                                            / s.totalSeats();

                    return new DayValue(
                            date.getDayOfWeek().getValue() % 7,
                            date.getDayOfWeek()
                                    .getDisplayName(
                                            TextStyle.FULL,
                                            Locale.ENGLISH
                                    ),
                            percentage
                    );
                })
                .collect(
                        Collectors.groupingBy(
                                DayValue::dow
                        )
                )
                .entrySet()
                .stream()
                .sorted(
                        Map.Entry.comparingByKey()
                )
                .map(e ->
                        new OccupancyByDayResponse(
                                e.getValue()
                                        .getFirst()
                                        .name(),
                                e.getKey(),
                                BigDecimal.valueOf(
                                        e.getValue()
                                                .stream()
                                                .mapToDouble(
                                                        DayValue::pct
                                                )
                                                .average()
                                                .orElse(0.0)
                                ).setScale(
                                        1,
                                        RoundingMode.HALF_UP
                                )
                        )
                )
                .toList();
    }


    // =========================================================
    // TOP MOVIES
    // =========================================================


    public List<TopMovieResponse> getTopMovies(
            LocalDate from,
            LocalDate to,
            int limit) {

        return client.topMovies(from, to, limit)
                .stream()
                .map(r ->
                        new TopMovieResponse(
                                r.movieId(),
                                r.title(),
                                r.posterUrl(),
                                bd(r.revenue()),
                                r.totalBookings(),
                                r.seatsSold()
                        )
                )
                .toList();
    }


    // =========================================================
    // PEAK BOOKING HOURS
    // =========================================================


    public List<PeakHourResponse> getPeakBookingHours(
            LocalDate from,
            LocalDate to) {

        return client.peakHours(from, to)
                .stream()
                .map(r ->
                        new PeakHourResponse(
                                r.hour(),
                                r.bookingCount(),
                                bd(r.revenue())
                        )
                )
                .toList();
    }


    // =========================================================
    // DAILY NEW USERS
    // =========================================================

  
    public List<DailyNewUsersResponse> getDailyNewUsers(
            LocalDate from,
            LocalDate to) {

        return client.dailyNewUsers(from, to)
                .stream()
                .map(r ->
                        new DailyNewUsersResponse(
                                r.date(),
                                r.newUsers()
                        )
                )
                .toList();
    }


    // =========================================================
    // REPEAT BOOKING RATE
    // =========================================================

   
    public RepeatBookingRateResponse getRepeatBookingRate(
            LocalDate from,
            LocalDate to) {

        RepeatRatePoint row =
                client.repeatRate(from, to);

        return new RepeatBookingRateResponse(
                row.totalUsers(),
                row.repeatUsers(),
                bd(row.repeatRatePct())
        );
    }


    // =========================================================
    // HELPERS
    // =========================================================

    private BigDecimal bd(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO
                : value;
    }


    private record DayValue(
            int dow,
            String name,
            double pct
    ) {
    }
}