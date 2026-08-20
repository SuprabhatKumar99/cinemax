package com.cinemax.booking_service.dto.response;

import java.math.BigDecimal;

public record SeatPriceDetail(
    String seatId,
    String seatType,
    BigDecimal price
) {}
