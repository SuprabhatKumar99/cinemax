package com.cinemax.movie_service.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import com.cinemax.movie_service.entity.Screen;
import com.cinemax.movie_service.entity.Show;

public record ShowResponse(
    UUID id,
    UUID movieId,
    String movieTitle,
    String moviePosterUrl,
    Integer movieDurationMinutes,
    UUID screenId,
    String screenName,
    Screen.ScreenType screenType,
    Object screenLayout,
    UUID theaterId,
    String theaterName,
    String city,
    LocalDateTime startTime,
    LocalDateTime endTime,
    String language,
    String subtitleLanguage,
    Map<String, BigDecimal> pricing,
    Integer availableSeats,
    Show.ShowStatus status
) {}
