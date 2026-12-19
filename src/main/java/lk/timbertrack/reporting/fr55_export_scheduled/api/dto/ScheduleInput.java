package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

/**
 * S-20.2 a schedule (the frontend's ScheduleInput). day: WEEKLY 1 = Monday ... 7 = Sunday; MONTHLY 1-28; DAILY 0.
 * time "HH:mm" in Asia/Colombo. recipients: addresses separated by commas, semicolons or spaces (at most 10).
 */
public record ScheduleInput(String name, String reportId, String format, String frequency, Integer day, String time, String coverage,
        String recipients, Boolean active) {
}
