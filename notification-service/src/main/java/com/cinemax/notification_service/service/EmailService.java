package com.cinemax.notification_service.service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.ClickTrackingSetting;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import com.sendgrid.helpers.mail.objects.OpenTrackingSetting;
import com.sendgrid.helpers.mail.objects.TrackingSettings;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final SendGrid      sendGrid;
    private final TemplateEngine templateEngine;

    @Value("${sendgrid.from-email}") private String fromEmail;
    @Value("${sendgrid.from-name}")  private String fromName;

    // ------------------------------------------------------------------ //
    //  Booking confirmation email
    // ------------------------------------------------------------------ //

    public void sendBookingConfirmation(BookingConfirmationEmailData data) {
    
        Map<String, Object> variables = new HashMap<>();

        variables.put("bookingRef", data.bookingRef());
        variables.put("movieTitle", data.movieTitle());
        variables.put("theaterName", data.theaterName());
        variables.put("theaterCity", data.theaterCity());
        variables.put("screenName", data.screenName());
        variables.put("showDate", data.showDate());
        variables.put("showTime", data.showTime());
        variables.put("seats", data.seats());
        variables.put("totalAmount", data.totalAmount());
        variables.put("qrCodeUrl", data.qrCodeUrl());
        variables.put("userName", data.userName());
        
        String html = renderTemplate("booking-confirmed", variables);

        log.info("Sending booking confirmation to email={}", data.toEmail());

        send(data.toEmail(), data.userName(),
             "Your booking is confirmed! 🎬 " + data.movieTitle(), html);
        log.info("Booking confirmation email sent to {}", data.toEmail());
    }

    // ------------------------------------------------------------------ //
    //  Booking cancellation email
    // ------------------------------------------------------------------ //

    public void sendBookingCancellation(BookingCancellationEmailData data) {
        // String html = renderTemplate("booking-cancellation", Map.of(
        //     "bookingRef",  data.bookingRef(),
        //     "movieTitle",  data.movieTitle(),
        //     "reason",      data.reason(),
        //     "userName",    data.userName()
        // ));
        Map<String, Object> variables = new HashMap<>();

        variables.put("bookingRef", data.bookingRef());
        variables.put("movieTitle", data.movieTitle());
        variables.put("reason", data.reason());
        variables.put("userName", data.userName());

        String html = renderTemplate("booking-cancellation", variables);

        send(data.toEmail(), data.userName(),
             "Booking Cancelled: " + data.bookingRef(), html);
        log.info("Cancellation email sent to {}", data.toEmail());
    }

    // ------------------------------------------------------------------ //
    //  Payment failure email
    // ------------------------------------------------------------------ //

    public void sendPaymentFailed(PaymentFailedEmailData data) {
        String html = renderTemplate("payment-failed", Map.of(
            "bookingRef",  data.bookingRef(),
            "movieTitle",  data.movieTitle(),
            "reason",      data.failureReason(),
            "userName",    data.userName(),
            "retryUrl",    data.retryUrl()
        ));
        send(data.toEmail(), data.userName(),
             "Payment failed for booking " + data.bookingRef(), html);
        log.info("Payment failure email sent to {}", data.toEmail());
    }

    // ------------------------------------------------------------------ //
    //  Core send
    // ------------------------------------------------------------------ //

    private void send(String toEmail, String toName, String subject, String htmlContent) {
        Email from    = new Email(fromEmail, fromName);
        Email to      = new Email(toEmail, toName);
        Content body  = new Content("text/html", htmlContent);
        Mail mail     = new Mail(from, subject, to, body);

        // Track opens/clicks via SendGrid
        mail.setTrackingSettings(buildTrackingSettings());

        Request request = new Request();
        try {
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            Response response = sendGrid.api(request);

            if (response.getStatusCode() >= 400) {
                log.error("SendGrid error — status={}, body={}",
                          response.getStatusCode(), response.getBody());
                throw new RuntimeException("SendGrid returned " + response.getStatusCode());
            }
        } catch (IOException e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
            throw new RuntimeException("Email send failed", e);
        }
    }

    private String renderTemplate(String templateName, Map<String, Object> variables) {
        Context ctx = new Context();
        variables.forEach(ctx::setVariable);
        return templateEngine.process(templateName, ctx);
    }

    private TrackingSettings buildTrackingSettings() {
        TrackingSettings settings = new TrackingSettings();
        ClickTrackingSetting clickTracking = new ClickTrackingSetting();
        clickTracking.setEnable(true);
        settings.setClickTrackingSetting(clickTracking);
        OpenTrackingSetting openTracking = new OpenTrackingSetting();
        openTracking.setEnable(true);
        settings.setOpenTrackingSetting(openTracking);
        return settings;
    }

    public void sendTestEmail(String to) {

        String subject = "Cinemax Test Email";

        String html = """
                <html>
                <body>
                    <h2>Cinemax Email Test</h2>
                    <p>This is a test email from the Cinemax notification service.</p>
                    <p>If you received this email, SendGrid is working correctly.</p>
                </body>
                </html>
                """;

        send(to, "boga" ,subject, html);
    }

    // ------------------------------------------------------------------ //
    //  Data records (populated by Kafka consumers)
    // ------------------------------------------------------------------ //

    public record BookingConfirmationEmailData(
        String toEmail, String userName, String bookingRef,
        String movieTitle, String theaterName, String theaterCity,
        String screenName, String showDate, String showTime,
        java.util.List<String> seats, String totalAmount,
        String qrCodeUrl
    ) {}

    public record BookingCancellationEmailData(
        String toEmail, String userName, String bookingRef,
        String movieTitle, String reason
    ) {}

    public record PaymentFailedEmailData(
        String toEmail, String userName, String bookingRef,
        String movieTitle, String failureReason, String retryUrl
    ) {}
}
