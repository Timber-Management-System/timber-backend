package lk.timbertrack.admin.fr56_notifications.service;

import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceResponse;
import lk.timbertrack.admin.fr56_notifications.domain.NotificationPreference;

/** Plain Java mapping between NotificationPreference and its DTOs. Add a field here when you add a column. */
public final class NotificationPreferenceMapper {

    private NotificationPreferenceMapper() {
    }

    public static NotificationPreferenceResponse toResponse(NotificationPreference e) {
        return new NotificationPreferenceResponse(
                e.getId(),
                e.getUserId(),
                e.getType(),
                e.getInApp(),
                e.getEmail(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(NotificationPreferenceRequest r, NotificationPreference e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.inApp() != null) {
            e.setInApp(r.inApp());
        }
        if (r.email() != null) {
            e.setEmail(r.email());
        }
    }
}
