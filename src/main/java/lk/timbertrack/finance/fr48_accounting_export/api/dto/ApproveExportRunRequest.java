package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.Size;

/**
 * Body for POST /finance/accounting-export/runs/{id}/approve.
 * Accepts both the skeleton ActionRequest shape (version, reason) and the frontend shape (note).
 */
public record ApproveExportRunRequest(
    Long version,
    @Size(max = 1000) String reason,
    @Size(max = 1000) String note) {

    /** Returns the trimmed approval/reconciliation note from {@code note} or {@code reason}. */
    public String resolvedNote() {
        if (note != null && !note.isBlank()) {
            return note.trim();
        }
        if (reason != null && !reason.isBlank()) {
            return reason.trim();
        }
        return null;
    }
}
