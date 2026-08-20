package com.cinemax.notification_service.dto;

public record PaymentFailedEmailData(
    String toEmail, String userName, String bookingRef,
    String movieTitle, String failureReason, String retryUrl
) {}