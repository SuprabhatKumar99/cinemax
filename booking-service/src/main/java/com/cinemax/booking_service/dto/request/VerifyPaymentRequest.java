package com.cinemax.booking_service.dto.request;

import jakarta.validation.constraints.NotBlank;

public record VerifyPaymentRequest(
    @NotBlank String gatewayOrderId,
    @NotBlank String gatewayPaymentId,
    @NotBlank String gatewaySignature
) {}
