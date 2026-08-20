package com.cinemax.movie_service.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.movie_service.dto.request.CreateShowRequest;
import com.cinemax.movie_service.dto.response.PriceResponse;
import com.cinemax.movie_service.dto.response.ShowResponse;
import com.cinemax.movie_service.service.ShowService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/shows")
@RequiredArgsConstructor
@Tag(name = "Shows", description = "Show scheduling and availability")
public class ShowController {

    private final ShowService showService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'THEATER_OWNER')")
    @Operation(summary = "Schedule a new show")
    public ResponseEntity<ShowResponse> create(@Valid @RequestBody CreateShowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showService.create(req));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get show details by ID")
    public ResponseEntity<ShowResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(showService.getById(id));
    }

    @GetMapping
    @Operation(summary = "Find shows for a movie in a city")
    public ResponseEntity<List<ShowResponse>> getAvailable(
            @RequestParam UUID movieId,
            @RequestParam String city) {
        return ResponseEntity.ok(showService.getAvailableShows(movieId, city));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'THEATER_OWNER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel a show")
    public void cancel(@PathVariable UUID id) {
        showService.cancel(id);
    }

    @GetMapping("/{id}/price/{seatType}")
    public ResponseEntity<PriceResponse> getSeatPrice(
            @PathVariable UUID id,
            @PathVariable String seatType) {

        BigDecimal price = showService.getSeatPrice(id, seatType);

        return ResponseEntity.ok(new PriceResponse(price));
    }
}