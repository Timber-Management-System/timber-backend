package lk.timbertrack.admin.fr56_notifications.api.dto;

import java.time.Instant;

/**
 * One notification as the bell and the notification centre show it (frontend AppNotification).
 * level: critical, warn, ok or info. emailStatus: PENDING, SENT, FAILED or null when no e-mail was due (FR-56.5).
 */
public record NotificationView(
        String id,
        String level,
        String module,
        String event,
        String title,
        String message,
        Instant createdAt,
        boolean read,
        String href,
        String emailStatus) {
}
