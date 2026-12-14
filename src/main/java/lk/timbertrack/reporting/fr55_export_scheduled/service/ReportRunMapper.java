package lk.timbertrack.reporting.fr55_export_scheduled.service;

import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportRunRequest;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportRunResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.domain.ReportRun;

/** Plain Java mapping between ReportRun and its DTOs. Add a field here when you add a column. */
public final class ReportRunMapper {

    private ReportRunMapper() {
    }

    public static ReportRunResponse toResponse(ReportRun e) {
        return new ReportRunResponse(
                e.getId(),
                e.getScheduleId(),
                e.getReportCode(),
                e.getParameters(),
                e.getRequestedBy(),
                e.getScheduledFor(),
                e.getStartedAt(),
                e.getFinishedAt(),
                e.getStatus(),
                e.getFileId(),
                e.getRowCount(),
                e.getAttempts(),
                e.getError(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ReportRunRequest r, ReportRun e) {
        if (r.scheduleId() != null) {
            e.setScheduleId(r.scheduleId());
        }
        if (r.reportCode() != null) {
            e.setReportCode(r.reportCode());
        }
        if (r.parameters() != null) {
            e.setParameters(r.parameters());
        }
        if (r.scheduledFor() != null) {
            e.setScheduledFor(r.scheduledFor());
        }
        if (r.startedAt() != null) {
            e.setStartedAt(r.startedAt());
        }
        if (r.finishedAt() != null) {
            e.setFinishedAt(r.finishedAt());
        }
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.rowCount() != null) {
            e.setRowCount(r.rowCount());
        }
        if (r.error() != null) {
            e.setError(r.error());
        }
    }
}
