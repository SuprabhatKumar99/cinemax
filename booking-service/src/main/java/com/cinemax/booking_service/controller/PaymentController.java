package com.cinemax.booking_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.booking_service.dto.UserPrincipal;
import com.cinemax.booking_service.dto.request.InitiatePaymentRequest;
import com.cinemax.booking_service.dto.request.RefundRequest;
import com.cinemax.booking_service.dto.request.VerifyPaymentRequest;
import com.cinemax.booking_service.dto.response.InitiatePaymentResponse;
import com.cinemax.booking_service.dto.response.RefundResponse;
import com.cinemax.booking_service.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Razorpay payment initiation, verification, and refunds")
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Step 3 — Initiate payment.
     * Creates a Razorpay order and returns the orderId + keyId for the frontend SDK.
     */
    @PostMapping("/initiate")
    @Operation(summary = "Create Razorpay order for a booking")
    public ResponseEntity<InitiatePaymentResponse> initiate(
            @Valid @RequestBody InitiatePaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
            paymentService.initiatePayment(req.bookingId(), principal.userId()));
    }

    /**
     * Step 4 — Verify payment.
     * Called after Razorpay checkout succeeds on the frontend.
     * Verifies HMAC signature, confirms booking, generates QR ticket.
     */
    @PostMapping("/verify")
    @Operation(summary = "Verify Razorpay payment signature and confirm booking")
    public ResponseEntity<Void> verify(
            @Valid @RequestBody VerifyPaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        paymentService.verifyAndCapture(req, principal.userId(), principal.email());
        return ResponseEntity.ok().build();
    }

    /**
     * Refund — for confirmed bookings only.
     */
    @PostMapping("/refund")
    @Operation(summary = "Refund a confirmed booking")
    public ResponseEntity<RefundResponse> refund(
            @Valid @RequestBody RefundRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
            paymentService.refund(req.bookingId(), principal.email(), principal.userId(), req.reason()));
    }
}
