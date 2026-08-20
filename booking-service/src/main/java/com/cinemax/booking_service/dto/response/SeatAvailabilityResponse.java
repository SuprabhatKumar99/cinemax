package com.cinemax.booking_service.dto.response;

import java.util.List;
import java.util.UUID;

import com.cinemax.booking_service.dto.SeatStatus;

public record SeatAvailabilityResponse(
    UUID showId,
    List<SeatStatus> seats
) {}
