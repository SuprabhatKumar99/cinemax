package com.cinemax.booking_service.dto;

// Razorpay sends this; we parse and verify
public record RazorpayWebhookEvent(
    String event,               // "payment.captured", "payment.failed", "refund.processed"
    RazorpayPayload payload
) {}
