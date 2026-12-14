package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/** What the API returns for one reporting.report_runs row. Secret columns are never included. */
public record ReportRunResponse(
        Long id,
        Long scheduleId,
        String reportCode,
        JsonNode parameters,
        Long requestedBy,
        Instant scheduledFor,
        Instant startedAt,
        Instant finishedAt,
        String status,
        Long fileId,
        Integer rowCount,
        Short attempts,
        String error,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
