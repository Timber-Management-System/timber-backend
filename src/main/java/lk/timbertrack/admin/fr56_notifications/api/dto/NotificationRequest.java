package lk.timbertrack.admin.fr56_notifications.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.notifications.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record NotificationRequest(
        @Size(max = 64) String type,
        @Size(max = 64) String severity,
        @Size(max = 255) String title,
        @Size(max = 4000) String body,
        @Size(max = 4000) String link,
        @Size(max = 64) String sourceType,
        Long sourceId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
