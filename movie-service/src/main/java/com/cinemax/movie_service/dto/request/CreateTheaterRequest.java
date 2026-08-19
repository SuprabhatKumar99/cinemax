package com.cinemax.movie_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTheaterRequest(
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 100) String city,
    @NotBlank @Size(max = 100) String locality,
    String address
) {}