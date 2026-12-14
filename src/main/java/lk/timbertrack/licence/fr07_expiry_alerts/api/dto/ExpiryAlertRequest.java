package lk.timbertrack.licence.fr07_expiry_alerts.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of licence.expiry_alerts.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ExpiryAlertRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String documentKind,
        @NotNull(groups = OnCreate.class) Long documentId,
        @NotNull(groups = OnCreate.class) LocalDate expiresOn,
        @NotNull(groups = OnCreate.class) @PositiveOrZero Integer thresholdDays,
        Instant sentAt,
        @NotNull(groups = OnUpdate.class) Long version) {
}
