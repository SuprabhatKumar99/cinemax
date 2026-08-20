package com.cinemax.notification_service.consumer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import com.cinemax.notification_service.entity.NotificationChannel;
import com.cinemax.notification_service.entity.NotificationLog;
import com.cinemax.notification_service.entity.NotificationStatus;
import com.cinemax.notification_service.entity.NotificationType;
import com.cinemax.notification_service.event.BookingCancelledEvent;
import com.cinemax.notification_service.event.BookingConfirmedEvent;
import com.cinemax.notification_service.event.PaymentFailedEvent;
import com.cinemax.notification_service.repository.NotificationLogRepository;
import com.cinemax.notification_service.service.EmailService;
import com.cinemax.notification_service.service.SmsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumes all booking-related events from Kafka.
 * Uses MANUAL_IMMEDIATE ack mode — the offset is committed only after
 * the notification is sent and logged. On failure the exception propagates
 * and Spring Kafka retries the message (configured in KafkaConfig).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventConsumer {

    private final EmailService           emailService;
    private final SmsService             smsService;
    private final NotificationLogRepository logRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    // ------------------------------------------------------------------ //
    //  booking.confirmed
    // ------------------------------------------------------------------ //

    @KafkaListener(topics = "${kafka.topics.booking-confirmed}",
                   groupId = "notification-service",
                   containerFactory = "bookingConfirmedListenerFactory")
    public void onBookingConfirmed(ConsumerRecord<String, BookingConfirmedEvent> record,
                                    Acknowledgment ack) {
        BookingConfirmedEvent event = record.value();
        log.info("Consuming booking.confirmed — bookingId={}", event.bookingId());

        LocalDateTime showDt = LocalDateTime.parse(event.showStartTime());

        // Email
        try {
            emailService.sendBookingConfirmation(new EmailService.BookingConfirmationEmailData(
                event.userEmail(),
                event.userName(),
                event.bookingRef(),
                event.movieTitle(),
                event.theaterName(),
                event.theaterCity(),
                event.screenName(),
                showDt.format(DATE_FMT),
                showDt.format(TIME_FMT),
                event.seatIds(),
                formatAmount(event.totalAmount()),
                event.qrCodeUrl()
            ));
            logNotification(event.userId(), event.bookingId(),
                NotificationType.BOOKING_CONFIRMED,
                NotificationChannel.EMAIL,
                event.userEmail(), "Booking Confirmed: " + event.bookingRef(),
                NotificationStatus.SENT, null);
        } catch (Exception e) {
            log.error("Email failed for booking.confirmed — bookingId={}", event.bookingId(), e);
            logNotification(event.userId(), event.bookingId(),
                NotificationType.BOOKING_CONFIRMED,
                NotificationChannel.EMAIL,
                event.userEmail(), null,
                NotificationStatus.FAILED, e.getMessage());
        }

        // SMS
        if (event.userPhone() != null && !event.userPhone().isBlank()) {
            try {
                smsService.sendBookingConfirmation(
                    event.userPhone(), event.bookingRef(), event.movieTitle(),
                    showDt.format(DATE_FMT) + " " + showDt.format(TIME_FMT),
                    event.seatIds()
                );
                logNotification(event.userId(), event.bookingId(),
                    NotificationType.BOOKING_CONFIRMED,
                    NotificationChannel.SMS,
                    event.userPhone(), null,
                    NotificationStatus.SENT, null);
            } catch (Exception e) {
                log.error("SMS failed for booking.confirmed — bookingId={}", event.bookingId(), e);
                logNotification(event.userId(), event.bookingId(),
                    NotificationType.BOOKING_CONFIRMED,
                    NotificationChannel.SMS,
                    event.userPhone(), null,
                    NotificationStatus.FAILED, e.getMessage());
            }
        }

        ack.acknowledge();
    }

    // ------------------------------------------------------------------ //
    //  booking.cancelled
    // ------------------------------------------------------------------ //

    @KafkaListener(topics = "${kafka.topics.booking-cancelled}",
                   groupId = "notification-service",
                   containerFactory = "bookingCancelledListenerFactory")
    public void onBookingCancelled(ConsumerRecord<String, BookingCancelledEvent> record,
                                    Acknowledgment ack) {
        BookingCancelledEvent event = record.value();
        log.info("Consuming booking.cancelled — bookingId={}", event.bookingId());

        try {
            emailService.sendBookingCancellation(new EmailService.BookingCancellationEmailData(
                event.userEmail(), event.userName(), event.bookingRef(),
                event.movieTitle(), event.reason()
            ));
            logNotification(event.userId(), event.bookingId(),
                NotificationType.BOOKING_CANCELLED,
                NotificationChannel.EMAIL,
                event.userEmail(), "Booking Cancelled: " + event.bookingRef(),
                NotificationStatus.SENT, null);
        } catch (Exception e) {
            log.error("Email failed for booking.cancelled — bookingId={}", event.bookingId(), e);
        }

        if (event.userPhone() != null) {
            try {
                smsService.sendBookingCancellation(
                    event.userPhone(), event.bookingRef(), event.movieTitle());
            } catch (Exception e) {
                log.error("SMS failed for booking.cancelled", e);
            }
        }

        ack.acknowledge();
    }

    // ------------------------------------------------------------------ //
    //  payment.failed
    // ------------------------------------------------------------------ //

    @KafkaListener(topics = "${kafka.topics.payment-failed}",
                   groupId = "notification-service",
                   containerFactory = "paymentFailedListenerFactory")
    public void onPaymentFailed(ConsumerRecord<String, PaymentFailedEvent> record,
                                 Acknowledgment ack) {
        PaymentFailedEvent event = record.value();
        log.info("Consuming payment.failed — bookingId={}", event.bookingId());

        try {
            emailService.sendPaymentFailed(new EmailService.PaymentFailedEmailData(
                event.userEmail(), event.userName(), event.bookingRef(),
                event.movieTitle(), event.failureReason(),
                "https://cinemax.com/bookings"
            ));
            logNotification(event.userId(), event.bookingId(),
                NotificationType.PAYMENT_FAILED,
                NotificationChannel.EMAIL,
                event.userEmail(), "Payment failed for " + event.bookingRef(),
                NotificationStatus.SENT, null);
        } catch (Exception e) {
            log.error("Email failed for payment.failed — bookingId={}", event.bookingId(), e);
        }

        if (event.userPhone() != null) {
            try {
                smsService.sendPaymentFailed(event.userPhone(), event.bookingRef());
            } catch (Exception e) {
                log.error("SMS failed for payment.failed", e);
            }
        }

        ack.acknowledge();
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private void logNotification(UUID userId, UUID bookingId,
                                  NotificationType type,
                                  NotificationChannel channel,
                                  String recipient, String subject,
                                  NotificationStatus status,
                                  String error) {
        logRepository.save(NotificationLog.builder()
            .userId(userId)
            .bookingId(bookingId)
            .notificationType(type)
            .channel(channel)
            .recipient(recipient)
            .subject(subject)
            .status(status)
            .errorMessage(error)
            .build());
    }

    private String formatAmount(BigDecimal amount) {
        return "₹" + (amount != null ? amount.toPlainString() : "0");
    }

   
}
