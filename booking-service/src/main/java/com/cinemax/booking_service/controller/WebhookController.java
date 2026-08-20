package com.cinemax.booking_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.booking_service.dto.RazorpayWebhookEvent;
import com.cinemax.booking_service.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Tag(name = "Webhooks", description = "Razorpay async payment event webhooks")
public class WebhookController {

    private final PaymentService paymentService;

    /**
     * Razorpay posts here for payment.captured / payment.failed events.
     * The raw body is used for HMAC signature verification — do NOT use @RequestBody
     * on a parsed object here, as Jackson parsing changes whitespace and breaks the HMAC.
     */
    @PostMapping("/razorpay")
    @Operation(summary = "Razorpay webhook receiver")
    public ResponseEntity<Void> razorpay(
            @RequestBody String rawBody,
            @RequestHeader("X-Razorpay-Signature") String signature) {

        // Parse the raw body manually after signature verification
        com.fasterxml.jackson.databind.ObjectMapper mapper =
            new com.fasterxml.jackson.databind.ObjectMapper();
        try {
            RazorpayWebhookEvent event = mapper.readValue(rawBody, RazorpayWebhookEvent.class);
            paymentService.handleWebhook(event, signature, rawBody);
        } catch (Exception e) {
            // Return 200 even on parse error — Razorpay retries on non-2xx
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.ok().build();
    }
}