package com.cinemax.booking_service.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record InitiatePaymentRequest(
    @NotNull UUID bookingId
) {}
