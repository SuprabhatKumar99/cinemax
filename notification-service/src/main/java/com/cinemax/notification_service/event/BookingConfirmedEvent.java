package com.cinemax.notification_service.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookingConfirmedEvent(
    UUID bookingId, String bookingRef,
    UUID userId, String userEmail, String userName, String userPhone,
    UUID showId, String movieTitle, String theaterName, String theaterCity,
    String screenName, String showStartTime, List<String> seatIds,
    BigDecimal totalAmount, String qrCodeUrl, Instant confirmedAt
) {}