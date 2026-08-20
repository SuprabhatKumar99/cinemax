package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record OccupancyByDayResponse(
    String     dayOfWeek,
    int        dowNumber,
    BigDecimal avgOccupancyPct
) {}
