package com.cinemax.movie_service.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.movie_service.dto.response.ShowResponse;
import com.cinemax.movie_service.service.ShowService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/public/shows")
@RequiredArgsConstructor
@Tag(name = "Public Shows", description = "Public showtime discovery before login")
public class PublicShowController {

    private final ShowService showService;

    @GetMapping("/cities")
    @Operation(summary = "Get cities with available shows for a movie")
    public ResponseEntity<List<String>> getCities(@RequestParam UUID movieId) {
        return ResponseEntity.ok(showService.getAvailableCities(movieId));
    }

    @GetMapping
    @Operation(summary = "Get public showtimes for a movie and city")
    public ResponseEntity<List<ShowResponse>> getAvailable(
            @RequestParam UUID movieId,
            @RequestParam String city) {
        return ResponseEntity.ok(showService.getAvailableShows(movieId, city));
    }
}
