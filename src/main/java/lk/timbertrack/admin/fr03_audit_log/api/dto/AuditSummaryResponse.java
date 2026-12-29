package lk.timbertrack.admin.fr03_audit_log.api.dto;

/** FR-03.5: counts for the current filter. */
public record AuditSummaryResponse(long events, long users, long updates, long approvals) {
}
