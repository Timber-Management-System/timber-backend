package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.case_items row. Secret columns are never included. */
public record CaseItemResponse(
        Long id,
        Long caseId,
        Long invoiceLineId,
        Long stockItemId,
        BigDecimal quantityM3,
        String reason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
