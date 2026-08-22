package com.cinemax.booking_service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.booking-confirmed}") private String bookingConfirmedTopic;
    @Value("${kafka.topics.booking-cancelled}") private String bookingCancelledTopic;
    @Value("${kafka.topics.payment-failed}")    private String paymentFailedTopic;
    @Value("${kafka.topics.seat-released}")     private String seatReleasedTopic;

    // ------------------------------------------------------------------ //
    //  Booking events
    // ------------------------------------------------------------------ //

    public void publishBookingConfirmed(BookingConfirmedEvent event) {
        send(bookingConfirmedTopic, event.bookingId().toString(), event);
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        send(bookingCancelledTopic, event.bookingId().toString(), event);
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        send(paymentFailedTopic, event.bookingId().toString(), event);
    }

    public void publishSeatReleased(SeatReleasedEvent event) {
        send(seatReleasedTopic, event.showId().toString(), event);
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private void send(String topic, String key, Object payload) {
        CompletableFuture<SendResult<String, Object>> future =
            kafkaTemplate.send(topic, key, payload);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event to topic={}, key={}: {}",
                          topic, key, ex.getMessage());
            } else {
                log.debug("Event published — topic={}, key={}, offset={}",
                          topic, key,
                          result.getRecordMetadata().offset());
            }
        });
    }

    // ------------------------------------------------------------------ //
    //  Event records (serialized to JSON by KafkaTemplate)
    // ------------------------------------------------------------------ //

    public record BookingConfirmedEvent(
        UUID bookingId,
        String bookingRef,
        UUID userId,
        String userEmail,       // fetched from auth claims
        UUID showId,
        String movieTitle,
        String theaterName,
        String theaterCity,
        String showStartTime,
        List<String> seatIds,
        BigDecimal totalAmount,
        String qrCodeUrl,
        Instant confirmedAt
    ) {}

    // public record BookingCancelledEvent(
    //     UUID bookingId,
    //     String bookingRef,
    //     UUID userId,
    //     String reason,
    //     Instant cancelledAt
    // ) {}
    public record BookingCancelledEvent(
        UUID bookingId,
        String bookingRef,
        UUID userId,
        String userEmail,
        String reason,
        Instant cancelledAt
    ) {}

    public record PaymentFailedEvent(
        UUID bookingId,
        String bookingRef,
        UUID userId,
        String failureReason,
        int attemptCount,
        Instant failedAt
    ) {}

    public record SeatReleasedEvent(
        UUID showId,
        List<String> seatIds,
        String reason,          // PAYMENT_FAILED, BOOKING_EXPIRED, USER_CANCELLED
        Instant releasedAt
    ) {}
}
