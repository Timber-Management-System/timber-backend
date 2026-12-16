package lk.timbertrack.licence.fr05_felling_permit.api.dto;

/** Counts for the register cards. expiringSoon = active and ending within 30 days. */
public record PermitSummaryResponse(long total, long active, long pending, long expiringSoon, long suspended, long expired) {
}
