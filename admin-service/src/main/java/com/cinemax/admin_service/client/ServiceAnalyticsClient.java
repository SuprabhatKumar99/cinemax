package com.cinemax.admin_service.client;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.DailyRevenuePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.DashboardKpiPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.OccupancyPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.PeakHourPoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.RepeatRatePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.TheaterRevenuePoint;
import com.cinemax.admin_service.client.dto.BookingAnalyticsDto.TopMoviePoint;
import com.cinemax.admin_service.client.dto.AuthAnalyticsDto.DailyNewUsersPoint;
import com.cinemax.admin_service.client.dto.MovieAnalyticsDto.ShowMetaPoint;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ServiceAnalyticsClient {

    private static final String BOOKING_BASE = "/api/v1/internal/admin/analytics";
    private static final String AUTH_BASE = "/api/v1/internal/admin/analytics";
    private static final String MOVIE_BASE = "/api/v1/internal/admin/analytics";

    // @Qualifier("loadBalancedRestClientBuilder")
    // private final RestClient.Builder restClientBuilder;
    private final RestClient restClient;

    @Autowired
    public ServiceAnalyticsClient(
        @LoadBalanced RestClient.Builder restClientBuilder
    ){
        this.restClient = restClientBuilder.build();
    }

    public DashboardKpiPoint bookingKpis(LocalDate from, LocalDate to) {
        return get("http://BOOKING-SERVICE" + BOOKING_BASE + "/kpis",
            "?from=" + from + "&to=" + to, DashboardKpiPoint.class);
    }

    public List<DailyRevenuePoint> dailyRevenue(LocalDate from, LocalDate to) {
        return getList("http://BOOKING-SERVICE" + BOOKING_BASE + "/revenue/daily",
            "?from=" + from + "&to=" + to, new ParameterizedTypeReference<>() {});
    }

    public List<TheaterRevenuePoint> theaterRevenue(int year, int month) {
        return getList("http://BOOKING-SERVICE" + BOOKING_BASE + "/revenue/theaters",
            "?year=" + year + "&month=" + month, new ParameterizedTypeReference<>() {});
    }

    public List<PeakHourPoint> peakHours(LocalDate from, LocalDate to) {
        return getList("http://BOOKING-SERVICE" + BOOKING_BASE + "/bookings/peak-hours",
            "?from=" + from + "&to=" + to, new ParameterizedTypeReference<>() {});
    }

    public List<TopMoviePoint> topMovies(LocalDate from, LocalDate to, int limit) {
        return getList("http://BOOKING-SERVICE" + BOOKING_BASE + "/movies/top",
            "?from=" + from + "&to=" + to + "&limit=" + limit, new ParameterizedTypeReference<>() {});
    }

    public List<OccupancyPoint> occupancy(LocalDate from, LocalDate to) {
        return getList("http://BOOKING-SERVICE" + BOOKING_BASE + "/occupancy",
            "?from=" + from + "&to=" + to, new ParameterizedTypeReference<>() {});
    }

    public RepeatRatePoint repeatRate(LocalDate from, LocalDate to) {
        return get("http://BOOKING-SERVICE" + BOOKING_BASE + "/users/repeat-rate",
            "?from=" + from + "&to=" + to, RepeatRatePoint.class);
    }

    public List<DailyNewUsersPoint> dailyNewUsers(LocalDate from, LocalDate to) {
        return getList("http://AUTH-SERVICE" + AUTH_BASE + "/users/daily",
            "?from=" + from + "&to=" + to, new ParameterizedTypeReference<>() {});
    }

    public List<ShowMetaPoint> showMeta(LocalDate from, LocalDate to) {
        return getList("http://MOVIE-SERVICE" + MOVIE_BASE + "/shows",
            "?from=" + from + "&to=" + to, new ParameterizedTypeReference<>() {});
    }

    private <T> T get(String url, String query, Class<T> type) {
        return restClient.get()
            .uri(url + query)
            .header(HttpHeaders.AUTHORIZATION, authorizationHeader())
            .retrieve()
            .body(type);
    }

    private <T> List<T> getList(String url, String query, ParameterizedTypeReference<List<T>> type) {
        return restClient.get()
            .uri(url + query)
            .header(HttpHeaders.AUTHORIZATION, authorizationHeader())
            .retrieve()
            .body(type);
    }

    private String authorizationHeader() {
        ServletRequestAttributes attrs =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attrs == null) {
            throw new IllegalStateException("No HTTP request context available");
        }

        String value = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing Authorization header");
        }
        return value;
    }
}
