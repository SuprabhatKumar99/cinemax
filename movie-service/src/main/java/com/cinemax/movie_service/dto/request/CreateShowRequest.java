package com.cinemax.movie_service.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import org.antlr.v4.runtime.misc.NotNull;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record CreateShowRequest(
    @NotNull UUID movieId,
    @NotNull UUID screenId,
    @NotNull LocalDateTime startTime,
    @NotBlank String language,
    String subtitleLanguage,
    @NotEmpty Map<String, BigDecimal> pricing   // { "REGULAR": 180.00, "VIP": 450.00 }
) {}
