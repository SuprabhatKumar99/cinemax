package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record DailyRevenueResponse(
    String     date,
    BigDecimal revenue,
    long       bookingCount
) {}