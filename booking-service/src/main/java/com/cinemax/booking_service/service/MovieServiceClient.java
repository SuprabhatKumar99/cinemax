package com.cinemax.booking_service.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.naming.ServiceUnavailableException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.cinemax.booking_service.dto.ScreenDetails;
import com.cinemax.booking_service.dto.ShowSnapshot;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * HTTP client for Movie Service (Phase 2).
 * All calls use the shared JWT passed from the incoming request context.
 */
@Service
@Slf4j
public class MovieServiceClient {

    private final WebClient webClient;

    public MovieServiceClient(
            WebClient.Builder builder,
            @Value("${services.movie-service-url}") String movieServiceUrl) {
        this.webClient = builder
            .baseUrl(movieServiceUrl)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, "application/json")
            .build();
    }

    // ------------------------------------------------------------------ //
    //  Show details — used to build the ShowSnapshot on booking create
    // ------------------------------------------------------------------ //

    public ShowDetails getShowDetails(UUID showId, String bearerToken) {
        return webClient.get()
            .uri("/api/v1/shows/{id}", showId)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
            .retrieve()
            .bodyToMono(ShowDetails.class)
            .timeout(Duration.ofSeconds(3))
            .onErrorMap(WebClientResponseException.NotFound.class,
                ex -> new ServiceUnavailableException("Show not found: " + showId))
            .onErrorMap(ex -> !(ex instanceof ServiceUnavailableException),
                ex -> new ServiceUnavailableException("Movie service unavailable: " + ex.getMessage()))
            .block();
    }

    // ------------------------------------------------------------------ //
    //  Seat pricing — dynamic price per seat type for a given show
    // ------------------------------------------------------------------ //

    public BigDecimal getSeatPrice(UUID showId, String seatType, String bearerToken) {
        return webClient.get()
            .uri("/api/v1/shows/{id}/price/{seatType}", showId, seatType)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
            .retrieve()
            .bodyToMono(PriceResponse.class)
            .timeout(Duration.ofSeconds(3))
            .onErrorResume(ex -> {
                log.error("Failed to fetch price for showId={}, seatType={}: {}",
                          showId, seatType, ex.getMessage());
                return Mono.error(new ServiceUnavailableException(
                    "Cannot fetch seat pricing: " + ex.getMessage()));
            })
            .map(PriceResponse::price)
            .block();
    }

    public List<ScreenDetails> getScreens(UUID theaterId, String bearerToken) {
        return webClient.get()
            .uri("/api/v1/theaters/{theaterId}/screens", theaterId)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
            .retrieve()
            .bodyToFlux(ScreenDetails.class)
            .timeout(Duration.ofSeconds(3))
            .collectList()
            .onErrorMap(ex ->
                new RuntimeException("Movie service unavailable while fetching screens: " + ex.getMessage()))
            .block();
    }

    // ------------------------------------------------------------------ //
    //  Internal response types (mirrors Movie Service DTOs)
    // ------------------------------------------------------------------ //

    public record ShowDetails(
        UUID id,
        UUID movieId,
        String movieTitle,
        String moviePosterUrl,
        Integer movieDurationMinutes,
        UUID screenId,
        String screenName,
        String screenType,
        Object screenLayout,
        UUID theaterId,
        String theaterName,
        String city,
        String startTime,
        String endTime,
        String language,
        Map<String, BigDecimal> pricing,
        Integer availableSeats,
        String status
    ) {
        /** Convert to the Booking entity's embedded snapshot. */
        public ShowSnapshot toSnapshot() {
            return ShowSnapshot.builder()
                .movieId(movieId())
                .movieTitle(movieTitle())
                .moviePosterUrl(moviePosterUrl())
                .theaterName(theaterName())
                .theaterCity(city())
                .screenName(screenName())
                .screenType(screenType())
                .startTime(startTime())
                .language(language())
                .build();
        }
    }

    public record PriceResponse(BigDecimal price) {}
}
