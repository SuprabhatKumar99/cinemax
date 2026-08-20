package com.cinemax.booking_service.exception;


/**
 * Custom exception for seat locking conflicts
 * Example: Seat already booked or temporarily locked
 */
public class SeatLockException extends RuntimeException {

    // Default constructor
    public SeatLockException() {
        super("Seat locking failed");
    }

    // Constructor with custom message
    public SeatLockException(String message) {
        super(message);
    }

    // Constructor with message and cause
    public SeatLockException(String message, Throwable cause) {
        super(message, cause);
    }
}