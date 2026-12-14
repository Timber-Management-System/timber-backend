package lk.timbertrack.admin.fr56_notifications.service;

import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationResponse;
import lk.timbertrack.admin.fr56_notifications.domain.Notification;

/** Plain Java mapping between Notification and its DTOs. Add a field here when you add a column. */
public final class NotificationMapper {

    private NotificationMapper() {
    }

    public static NotificationResponse toResponse(Notification e) {
        return new NotificationResponse(
                e.getId(),
                e.getUserId(),
                e.getType(),
                e.getSeverity(),
                e.getTitle(),
                e.getBody(),
                e.getLink(),
                e.getSourceType(),
                e.getSourceId(),
                e.getReadAt(),
                e.getEmailedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(NotificationRequest r, Notification e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.severity() != null) {
            e.setSeverity(r.severity());
        }
        if (r.title() != null) {
            e.setTitle(r.title());
        }
        if (r.body() != null) {
            e.setBody(r.body());
        }
        if (r.link() != null) {
            e.setLink(r.link());
        }
        if (r.sourceType() != null) {
            e.setSourceType(r.sourceType());
        }
        if (r.sourceId() != null) {
            e.setSourceId(r.sourceId());
        }
    }
}
