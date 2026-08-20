package com.cinemax.booking_service.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.cinemax.booking_service.dto.ShowSnapshot;
import com.cinemax.booking_service.entity.enums.BookingStatus;

public record BookingResponse(
    UUID id,
    String bookingRef,
    UUID showId,
    ShowSnapshot showSnapshot,
    List<SeatDetail> seats,
    BigDecimal totalAmount,
    BigDecimal convenienceFee,
    BigDecimal grandTotal,
    BookingStatus status,
    String qrCodeUrl,
    String expiresAt,
    String createdAt
) {}