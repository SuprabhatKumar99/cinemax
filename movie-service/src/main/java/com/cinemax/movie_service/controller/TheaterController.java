package com.cinemax.movie_service.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.movie_service.dto.request.CreateScreenRequest;
import com.cinemax.movie_service.dto.request.CreateTheaterRequest;
import com.cinemax.movie_service.dto.response.ScreenResponse;
import com.cinemax.movie_service.dto.response.TheaterResponse;
import com.cinemax.movie_service.service.TheaterService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/theaters")
@RequiredArgsConstructor
@Tag(name = "Theaters", description = "Theater and screen management")
public class TheaterController {

    private final TheaterService theaterService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'THEATER_OWNER')")
    @Operation(summary = "Register a new theater")
    public ResponseEntity<TheaterResponse> create(@Valid @RequestBody CreateTheaterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(theaterService.create(req));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TheaterResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(theaterService.getById(id));
    }

    @GetMapping("/city/{city}")
    @Operation(summary = "List all active theaters in a city")
    public ResponseEntity<List<TheaterResponse>> getByCity(@PathVariable String city) {
        return ResponseEntity.ok(theaterService.getByCity(city));
    }

    @PostMapping("/{theaterId}/screens")
    @PreAuthorize("hasAnyRole('ADMIN', 'THEATER_OWNER')")
    @Operation(summary = "Add a screen to a theater")
    public ResponseEntity<ScreenResponse> addScreen(
            @PathVariable UUID theaterId,
            @Valid @RequestBody CreateScreenRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(theaterService.addScreen(theaterId, req));
    }

    @GetMapping("/{theaterId}/screens")
    @Operation(summary = "List all screens in a theater")
    public ResponseEntity<List<ScreenResponse>> getScreens(@PathVariable UUID theaterId) {
        return ResponseEntity.ok(theaterService.getScreens(theaterId));
    }
}