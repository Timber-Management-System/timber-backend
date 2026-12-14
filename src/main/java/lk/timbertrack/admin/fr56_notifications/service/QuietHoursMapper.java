package lk.timbertrack.admin.fr56_notifications.service;

import lk.timbertrack.admin.fr56_notifications.api.dto.QuietHoursRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.QuietHoursResponse;
import lk.timbertrack.admin.fr56_notifications.domain.QuietHours;

/** Plain Java mapping between QuietHours and its DTOs. Add a field here when you add a column. */
public final class QuietHoursMapper {

    private QuietHoursMapper() {
    }

    public static QuietHoursResponse toResponse(QuietHours e) {
        return new QuietHoursResponse(
                e.getId(),
                e.getUserId(),
                e.getStartTime(),
                e.getEndTime(),
                e.getEnabled(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(QuietHoursRequest r, QuietHours e) {
        if (r.startTime() != null) {
            e.setStartTime(r.startTime());
        }
        if (r.endTime() != null) {
            e.setEndTime(r.endTime());
        }
        if (r.enabled() != null) {
            e.setEnabled(r.enabled());
        }
    }
}
