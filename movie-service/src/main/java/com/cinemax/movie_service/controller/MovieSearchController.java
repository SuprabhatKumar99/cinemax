package com.cinemax.movie_service.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.movie_service.dto.response.MovieSearchResponse;
import com.cinemax.movie_service.service.MovieSearchService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/movies/search")
@RequiredArgsConstructor
@Tag(name = "Movie Search", description = "Elasticsearch-powered movie search")
public class MovieSearchController {

    private final MovieSearchService searchService;

    @GetMapping
    @Operation(summary = "Full-text search across title, cast, genres")
    public ResponseEntity<List<MovieSearchResponse>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "false") boolean nowShowing,
            @RequestParam(defaultValue = "0")     int from,
            @RequestParam(defaultValue = "20")    int size) {
        return ResponseEntity.ok(searchService.search(q, nowShowing, from, size));
    }

    @GetMapping("/autocomplete")
    @Operation(summary = "Title prefix autocomplete for search bar")
    public ResponseEntity<List<String>> autocomplete(
            @RequestParam String q,
            @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.ok(searchService.autocomplete(q, size));
    }

    @GetMapping("/filter")
    @Operation(summary = "Filter movies by genre, language, and status")
    public ResponseEntity<List<MovieSearchResponse>> filter(
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0")  int from,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.filter(genre, language, status, from, size));
    }
}