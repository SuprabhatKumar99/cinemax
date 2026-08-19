package com.cinemax.movie_service.dto.response;

import java.util.UUID;

import com.cinemax.movie_service.entity.Screen;

public record ScreenResponse(
    UUID id,
    String name,
    Screen.ScreenType type,
    Integer totalSeats,
    Object layout,
    boolean active
) {}
