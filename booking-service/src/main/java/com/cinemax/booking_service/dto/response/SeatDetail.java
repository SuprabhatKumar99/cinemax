package com.cinemax.booking_service.dto.response;

import java.math.BigDecimal;

public record SeatDetail(
    String seatId,
    String seatType,
    String rowLabel,
    Integer seatNumber,
    BigDecimal price
) {}
