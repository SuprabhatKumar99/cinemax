package com.cinemax.booking_service.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record RefundResponse(
    UUID bookingId,
    String bookingRef,
    BigDecimal refundAmount,
    String status,
    String message
) {}
