package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.credit_notes row. Secret columns are never included. */
public record CreditNoteResponse(
        Long id,
        String creditNoteNo,
        Long invoiceId,
        Long caseId,
        BigDecimal amount,
        String reason,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
