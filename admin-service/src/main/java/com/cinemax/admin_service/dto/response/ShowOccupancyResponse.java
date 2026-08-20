package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record ShowOccupancyResponse(
    String     showId,
    String     movieTitle,
    String     showDate,
    int        totalSeats,
    long       bookedSeats,
    BigDecimal occupancyPct
) {}
