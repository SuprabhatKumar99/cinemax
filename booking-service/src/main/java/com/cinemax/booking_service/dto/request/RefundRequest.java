package com.cinemax.booking_service.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record RefundRequest(
    @NotNull UUID bookingId,
    String reason
) {}
