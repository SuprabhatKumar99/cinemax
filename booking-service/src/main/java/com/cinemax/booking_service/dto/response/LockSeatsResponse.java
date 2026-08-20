package com.cinemax.booking_service.dto.response;

import java.util.List;

public record LockSeatsResponse(
    boolean success,
    String lockToken,           // opaque token stored in Redis, returned to client
    long expiresInSeconds,
    List<String> lockedSeats,
    List<SeatPriceDetail> pricing
) {}
