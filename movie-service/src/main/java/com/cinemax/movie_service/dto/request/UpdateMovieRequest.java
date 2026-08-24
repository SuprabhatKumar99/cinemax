package com.cinemax.movie_service.dto.request;

import java.time.LocalDate;
import java.util.List;

import com.cinemax.movie_service.entity.Movie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateMovieRequest(
    @Size(max = 200) String title,
    String description,
    @Min(1) @Max(600) Integer durationMinutes,
    LocalDate releaseDate,
    String certificate,
    List<String> genres,
    List<String> castMembers,
    List<String> languages,
    String posterUrl,
    String trailerUrl,
    Double imdbRating,
    Movie.MovieStatus status
) {}