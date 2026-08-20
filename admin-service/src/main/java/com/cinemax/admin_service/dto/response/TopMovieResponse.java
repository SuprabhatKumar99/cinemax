package com.cinemax.admin_service.dto.response;

import java.math.BigDecimal;

public record TopMovieResponse(
    String     movieId,
    String     title,
    String     posterUrl,
    BigDecimal revenue,
    long       totalBookings,
    long       seatsSold
) {}
