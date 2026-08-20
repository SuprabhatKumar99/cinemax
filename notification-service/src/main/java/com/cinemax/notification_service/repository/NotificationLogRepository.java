package com.cinemax.notification_service.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.cinemax.notification_service.entity.NotificationLog;
import com.cinemax.notification_service.entity.NotificationType;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    List<NotificationLog> findByUserId(UUID userId);

    List<NotificationLog> findByBookingId(UUID bookingId);

    @Query("SELECT n FROM NotificationLog n WHERE n.status = 'FAILED' AND n.sentAt > :since")
    List<NotificationLog> findRecentFailures(Instant since);

    long countByNotificationTypeAndSentAtBetween(
        NotificationType type, Instant from, Instant to);
}