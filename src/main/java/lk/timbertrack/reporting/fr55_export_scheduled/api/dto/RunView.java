package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

/**
 * One delivery (the frontend's ExportRun). at: company date-time "yyyy-MM-ddTHH:mm". status: RUNNING, DELIVERED or
 * FAILED; error: NOT_AVAILABLE, RENDER_FAILED, MAILBOX_FULL or MAIL_FAILED. by: who ran it, or "Scheduler".
 */
public record RunView(String id, String scheduleId, String reportId, String format, String at, String status, String recipients,
        Integer rows, Integer sizeKb, String error, String by, int attempts, String from, String to) {
}
