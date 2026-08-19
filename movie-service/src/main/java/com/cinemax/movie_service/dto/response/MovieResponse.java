package com.cinemax.movie_service.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.cinemax.movie_service.entity.Movie;

public record MovieResponse(
    UUID id,
    String title,
    String description,
    Integer durationMinutes,
    LocalDate releaseDate,
    String language,
    String certificate,
    List<String> genres,
    List<String> castMembers,
    List<String> languages,
    String posterUrl,
    String trailerUrl,
    Double imdbRating,
    Movie.MovieStatus status
) {}
