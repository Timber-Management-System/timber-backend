package lk.timbertrack.admin.fr56_notifications.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.quiet_hours.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record QuietHoursRequest(
        LocalTime startTime,
        LocalTime endTime,
        Boolean enabled,
        @NotNull(groups = OnUpdate.class) Long version) {
}
