package com.cinemax.notification_service.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SmsService {

    @Value("${twilio.account-sid}")  private String accountSid;
    @Value("${twilio.auth-token}")   private String authToken;
    @Value("${twilio.from-number}")  private String fromNumber;

    @PostConstruct
    void init() {
        Twilio.init(accountSid, authToken);
        log.info("Twilio SMS service initialized");
    }

    // ------------------------------------------------------------------ //
    //  Send SMS
    // ------------------------------------------------------------------ //

    public void sendBookingConfirmation(String toPhone, String bookingRef,
                                         String movieTitle, String showDateTime,
                                         java.util.List<String> seats) {
        String body = """
            🎬 CinemaX Booking Confirmed!
            Ref: %s
            Movie: %s
            Show: %s
            Seats: %s
            Show this SMS or QR code at the gate.
            """.formatted(bookingRef, movieTitle, showDateTime,
                          String.join(", ", seats)).strip();
        send(toPhone, body);
    }

    public void sendBookingCancellation(String toPhone, String bookingRef, String movieTitle) {
        String body = "CinemaX: Your booking %s for %s has been cancelled. Refund (if applicable) will be processed in 5–7 business days."
            .formatted(bookingRef, movieTitle);
        send(toPhone, body);
    }

    public void sendPaymentFailed(String toPhone, String bookingRef) {
        String body = "CinemaX: Payment failed for booking %s. Your seats have been released. Please try booking again."
            .formatted(bookingRef);
        send(toPhone, body);
    }

    public void sendShowReminder(String toPhone, String movieTitle,
                                  String showTime, String theaterName) {
        String body = "⏰ CinemaX Reminder: %s at %s, %s. See you at the show!"
            .formatted(movieTitle, showTime, theaterName);
        send(toPhone, body);
    }

    // ------------------------------------------------------------------ //
    //  Core send
    // ------------------------------------------------------------------ //

    private void send(String toPhone, String body) {
        try {
            Message message = Message.creator(
                new PhoneNumber(toPhone),
                new PhoneNumber(fromNumber),
                body
            ).create();

            log.info("SMS sent — to={}, sid={}", toPhone, message.getSid());

        } catch (Exception e) {
            log.error("Twilio SMS failed — to={}: {}", toPhone, e.getMessage());
            throw new RuntimeException("SMS send failed: " + e.getMessage(), e);
        }
    }
}
