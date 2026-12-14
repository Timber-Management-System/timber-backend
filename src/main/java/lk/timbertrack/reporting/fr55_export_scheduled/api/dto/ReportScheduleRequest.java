package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalTime;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of reporting.report_schedules.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ReportScheduleRequest(
        @Size(max = 255) String name,
        @Size(max = 64) String reportCode,
        JsonNode parameters,
        @Size(max = 64) String frequency,
        LocalTime runTime,
        @PositiveOrZero Short dayOfWeek,
        @PositiveOrZero Short dayOfMonth,
        JsonNode recipients,
        @Size(max = 64) String format,
        Long ownerId,
        Boolean active,
        Instant nextRunAt,
        @NotNull(groups = OnUpdate.class) Long version) {
}
