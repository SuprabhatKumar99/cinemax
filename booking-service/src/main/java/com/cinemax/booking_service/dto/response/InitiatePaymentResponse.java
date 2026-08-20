package com.cinemax.booking_service.dto.response;

import java.math.BigDecimal;

public record InitiatePaymentResponse(
    String gatewayOrderId,      // Pass to Razorpay checkout SDK on frontend
    String currency,
    BigDecimal amount,
    String bookingRef,
    String keyId                // Razorpay public key ID (safe to expose)
) {}
