package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.case_resolutions row. Secret columns are never included. */
public record CaseResolutionResponse(
        Long id,
        Long caseId,
        String type,
        BigDecimal amount,
        String note,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
