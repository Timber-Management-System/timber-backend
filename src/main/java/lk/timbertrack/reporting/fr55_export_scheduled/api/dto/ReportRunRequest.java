package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of reporting.report_runs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ReportRunRequest(
        Long scheduleId,
        @Size(max = 64) String reportCode,
        JsonNode parameters,
        Instant scheduledFor,
        Instant startedAt,
        Instant finishedAt,
        Long fileId,
        @PositiveOrZero Integer rowCount,
        @Size(max = 4000) String error,
        @NotNull(groups = OnUpdate.class) Long version) {
}
