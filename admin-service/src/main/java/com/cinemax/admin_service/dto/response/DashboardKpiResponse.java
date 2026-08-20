package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record DashboardKpiResponse(
    BigDecimal totalRevenue,
    long       totalBookings,
    long       uniqueUsers,
    BigDecimal avgBookingValue,
    long       totalSeatsSold,
    long       cancellations,
    BigDecimal cancellationRate   // as a percentage e.g. 4.2
) {}
