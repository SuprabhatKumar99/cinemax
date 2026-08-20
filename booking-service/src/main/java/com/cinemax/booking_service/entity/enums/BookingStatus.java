package com.cinemax.booking_service.entity.enums;

public enum BookingStatus {
    PENDING,        // seats locked, awaiting payment
    CONFIRMED,      // payment successful
    CANCELLED,      // user cancelled or payment failed after retries
    EXPIRED         // lock TTL elapsed before payment
}
