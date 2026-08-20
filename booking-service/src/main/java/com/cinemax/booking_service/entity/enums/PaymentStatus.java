package com.cinemax.booking_service.entity.enums;

public enum PaymentStatus {
    CREATED,        // Razorpay order created
    ATTEMPTED,      // User initiated payment
    CAPTURED,       // Payment successful + verified
    FAILED,         // Failed — can retry
    REFUNDED        // Refund processed
}
