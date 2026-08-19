package com.cinemax.movie_service.dto.response;

import java.util.UUID;

public record TheaterResponse(
    UUID id,
    String name,
    String city,
    String locality,
    String address,
    UUID ownerId,
    int screenCount,
    boolean active
) {}