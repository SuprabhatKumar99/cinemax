package com.cinemax.booking_service.dto;

import java.math.BigDecimal;

import com.cinemax.booking_service.dto.enums.AvailabilityState;

public record SeatStatus(
    String seatId,
    String seatType,
    String rowLabel,
    Integer seatNumber,
    AvailabilityState state,    // AVAILABLE, LOCKED, BOOKED
    BigDecimal price
) {}