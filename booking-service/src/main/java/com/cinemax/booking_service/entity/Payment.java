package com.cinemax.booking_service.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.cinemax.booking_service.entity.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_payments_booking",    columnList = "booking_id"),
    @Index(name = "idx_payments_order_id",   columnList = "gateway_order_id"),
    @Index(name = "idx_payments_payment_id", columnList = "gateway_payment_id")
})
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 5, nullable = false)
    @Builder.Default
    private String currency = "INR";

    // Razorpay IDs
    @Column(name = "gateway_order_id", length = 100)
    private String gatewayOrderId;      // order_XXXXX (created by us)

    @Column(name = "gateway_payment_id", length = 100)
    private String gatewayPaymentId;    // pay_XXXXX (from Razorpay after success)

    @Column(name = "gateway_signature", length = 255)
    private String gatewaySignature;    // HMAC signature for verification

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "attempt_count")
    @Builder.Default
    private int attemptCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate void onUpdate() { this.updatedAt = Instant.now(); }

    
}