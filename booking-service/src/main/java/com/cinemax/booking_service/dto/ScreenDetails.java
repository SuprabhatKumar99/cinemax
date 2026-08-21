package com.cinemax.booking_service.dto;

import java.util.UUID;

public record ScreenDetails(
    UUID id,
    String name,
    String type,
    Integer totalSeats,
    Object layout,
    boolean active
) {}
