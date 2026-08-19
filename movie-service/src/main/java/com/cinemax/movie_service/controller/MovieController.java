package com.cinemax.movie_service.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.movie_service.dto.request.CreateMovieRequest;
import com.cinemax.movie_service.dto.request.UpdateMovieRequest;
import com.cinemax.movie_service.dto.response.MovieResponse;
import com.cinemax.movie_service.dto.response.PageResponse;
import com.cinemax.movie_service.entity.Movie;
import com.cinemax.movie_service.service.MovieService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
@Tag(name = "Movies", description = "Movie catalogue management")
public class MovieController {

    private final MovieService movieService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a movie (Admin only)")
    public ResponseEntity<MovieResponse> create(@Valid @RequestBody CreateMovieRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movieService.create(req));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get movie by ID")
    public ResponseEntity<MovieResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(movieService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List all movies with optional status filter")
    public ResponseEntity<PageResponse<MovieResponse>> getAll(
            @RequestParam(required = false) Movie.MovieStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "releaseDate") String sortBy) {
        return ResponseEntity.ok(movieService.getAll(status, page, size, sortBy));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update movie (Admin only)")
    public ResponseEntity<MovieResponse> update(@PathVariable UUID id,
                                                @Valid @RequestBody UpdateMovieRequest req) {
        return ResponseEntity.ok(movieService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete movie (Admin only)")
    public void delete(@PathVariable UUID id) {
        movieService.delete(id);
    }

    // @PostMapping(value = "/{id}/poster",
    //              consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    // @PreAuthorize("hasRole('ADMIN')")
    // @Operation(summary = "Upload movie poster to S3")
    // public ResponseEntity<PosterUploadResponse> uploadPoster(
    //         @PathVariable UUID id,
    //         @RequestPart("file") MultipartFile file) {
    //     return ResponseEntity.ok(movieService.uploadPoster(id, file));
    // }
}