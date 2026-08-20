package com.cinemax.booking_service.exception;

/**
 * Custom exception for booking-related failures
 * Example: Booking failed, seats unavailable, invalid booking request
 */
public class BookingException extends RuntimeException {

    // Default constructor
    public BookingException() {
        super("Booking failed");
    }

    // Constructor with custom message
    public BookingException(String message) {
        super(message);
    }

    // Constructor with message and cause
    public BookingException(String message, Throwable cause) {
        super(message, cause);
    }
}