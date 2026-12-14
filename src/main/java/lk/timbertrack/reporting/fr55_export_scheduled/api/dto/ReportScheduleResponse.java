package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalTime;

/** What the API returns for one reporting.report_schedules row. Secret columns are never included. */
public record ReportScheduleResponse(
        Long id,
        String name,
        String reportCode,
        JsonNode parameters,
        String frequency,
        LocalTime runTime,
        Short dayOfWeek,
        Short dayOfMonth,
        JsonNode recipients,
        String format,
        Long ownerId,
        Boolean active,
        Instant nextRunAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
