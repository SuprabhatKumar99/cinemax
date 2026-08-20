package com.cinemax.notification_service.dto;

public record BookingConfirmationEmailData(
        String toEmail, String userName, String bookingRef,
        String movieTitle, String theaterName, String theaterCity,
        String screenName, String showDate, String showTime,
        java.util.List<String> seats, String totalAmount,
        String qrCodeUrl
) {}