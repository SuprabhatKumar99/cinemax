package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record TheaterRevenueResponse(
    String     theaterName,
    String     theaterCity,
    BigDecimal revenue,
    long       bookings,
    long       seatsSold
) {}
