package com.cinemax.notification_service.event;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(
    UUID bookingId, String bookingRef,
    UUID userId, String userEmail, String userName, String userPhone,
    String movieTitle, String failureReason,
    int attemptCount, Instant failedAt
) {}