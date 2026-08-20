package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record RepeatBookingRateResponse(
    long       totalUsers,
    long       repeatUsers,
    BigDecimal repeatRatePct
) {}