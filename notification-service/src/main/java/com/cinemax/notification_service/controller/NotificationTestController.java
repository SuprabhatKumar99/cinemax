package com.cinemax.notification_service.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.cinemax.notification_service.service.EmailService;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationTestController {

    private final EmailService emailService;

    public NotificationTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/test-email")
    public ResponseEntity<?> testEmail(@RequestBody Map<String, String> request) {

        String to = request.get("to");

        if (to == null || to.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Recipient email 'to' is required"));
        }

        try {
            emailService.sendTestEmail(to);

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "message", "Test email sent successfully",
                            "to", to
                    )
            );

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to send test email",
                            "error", e.getMessage()
                    ));
        }
    }
}