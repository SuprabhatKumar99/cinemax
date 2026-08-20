package com.cinemax.booking_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cinemax.booking_service.entity.Payment;
import com.cinemax.booking_service.entity.enums.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    Optional<Payment> findByBookingIdAndStatus(UUID bookingId, PaymentStatus status);

    List<Payment> findByBookingId(UUID bookingId);
}