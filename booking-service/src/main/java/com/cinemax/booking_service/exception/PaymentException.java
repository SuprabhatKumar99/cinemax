package com.cinemax.booking_service.exception;
 
/**
 * Custom exception for payment-related failures
 * Example: Payment declined, transaction failed, gateway timeout
 */
public class PaymentException extends RuntimeException {

    // Default constructor
    public PaymentException() {
        super("Payment processing failed");
    }

    // Constructor with custom message
    public PaymentException(String message) {
        super(message);
    }

    // Constructor with message and cause
    public PaymentException(String message, Throwable cause) {
        super(message, cause);
    }
}