package com.cinemax.booking_service.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(
    @NotNull UUID showId,
    @NotEmpty @Size(max = 10) List<String> seatIds,
    @NotBlank String lockToken      // must match the token from LockSeatsResponse
) {}