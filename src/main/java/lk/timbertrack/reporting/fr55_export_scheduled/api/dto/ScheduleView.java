package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import java.time.Instant;

/** A schedule (the frontend's Schedule). updatedAt is a company date-time "yyyy-MM-ddTHH:mm"; nextRunAt is when it runs next. */
public record ScheduleView(String id, String name, String reportId, String format, String frequency, int day, String time, String coverage,
        String recipients, boolean active, String owner, String updatedAt, Instant nextRunAt) {
}
