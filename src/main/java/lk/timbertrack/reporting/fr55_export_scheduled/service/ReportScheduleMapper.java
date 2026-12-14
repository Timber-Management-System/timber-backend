package lk.timbertrack.reporting.fr55_export_scheduled.service;

import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportScheduleRequest;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportScheduleResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.domain.ReportSchedule;

/** Plain Java mapping between ReportSchedule and its DTOs. Add a field here when you add a column. */
public final class ReportScheduleMapper {

    private ReportScheduleMapper() {
    }

    public static ReportScheduleResponse toResponse(ReportSchedule e) {
        return new ReportScheduleResponse(
                e.getId(),
                e.getName(),
                e.getReportCode(),
                e.getParameters(),
                e.getFrequency(),
                e.getRunTime(),
                e.getDayOfWeek(),
                e.getDayOfMonth(),
                e.getRecipients(),
                e.getFormat(),
                e.getOwnerId(),
                e.getActive(),
                e.getNextRunAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ReportScheduleRequest r, ReportSchedule e) {
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.reportCode() != null) {
            e.setReportCode(r.reportCode());
        }
        if (r.parameters() != null) {
            e.setParameters(r.parameters());
        }
        if (r.frequency() != null) {
            e.setFrequency(r.frequency());
        }
        if (r.runTime() != null) {
            e.setRunTime(r.runTime());
        }
        if (r.dayOfWeek() != null) {
            e.setDayOfWeek(r.dayOfWeek());
        }
        if (r.dayOfMonth() != null) {
            e.setDayOfMonth(r.dayOfMonth());
        }
        if (r.recipients() != null) {
            e.setRecipients(r.recipients());
        }
        if (r.format() != null) {
            e.setFormat(r.format());
        }
        if (r.ownerId() != null) {
            e.setOwnerId(r.ownerId());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
        if (r.nextRunAt() != null) {
            e.setNextRunAt(r.nextRunAt());
        }
    }
}
