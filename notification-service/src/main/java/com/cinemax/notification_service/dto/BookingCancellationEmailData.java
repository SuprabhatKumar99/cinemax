package com.cinemax.notification_service.dto;

public record BookingCancellationEmailData(
    String toEmail, String userName, String bookingRef,
    String movieTitle, String reason
) {}
