package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record PeakHourResponse(
    int        hour,             // 0–23
    long       bookingCount,
    BigDecimal revenue
) {}
