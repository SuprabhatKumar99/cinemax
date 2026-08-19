package com.cinemax.movie_service.dto.request;

import org.antlr.v4.runtime.misc.NotNull;

import com.cinemax.movie_service.entity.Screen;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateScreenRequest(
    @NotBlank @Size(max = 50) String name,
    @NotNull Screen.ScreenType type,
    @NotNull @Min(1) Integer totalSeats,
    @NotNull Object layout    // validated separately
) {}
