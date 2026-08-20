package com.cinemax.booking_service.dto;

public record RazorpayPaymentItem(
    String id,
    String order_id,
    String status,
    Long amount,
    String error_description
) {}
