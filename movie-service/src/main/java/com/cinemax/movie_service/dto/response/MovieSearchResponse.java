package com.cinemax.movie_service.dto.response;

import java.time.LocalDate;
import java.util.List;

public record MovieSearchResponse(
        String id,
        String title,
        List<String> genres,
        List<String> languages,
        String certificate,
        Double imdbRating,
        String posterUrl,
        String status,
        LocalDate releaseDate
) {}