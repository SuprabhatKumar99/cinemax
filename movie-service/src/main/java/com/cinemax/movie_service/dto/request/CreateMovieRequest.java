package com.cinemax.movie_service.dto.request;

import java.time.LocalDate;
import java.util.List;

import com.cinemax.movie_service.entity.Movie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMovieRequest(
    @NotBlank @Size(max = 200)
    String title,

    String description,

    @NotNull @Min(1) @Max(600)
    Integer durationMinutes,

    @NotNull
    LocalDate releaseDate,

    @NotBlank @Size(max = 10)
    String language,

    @Size(max = 10)
    String certificate,

    @NotEmpty
    List<String> genres,

    List<String> castMembers,
    List<String> languages,

    String posterUrl,

    String trailerUrl,

    Double imdbRating,

    Movie.MovieStatus status
) {}