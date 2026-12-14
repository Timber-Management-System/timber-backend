package lk.timbertrack.finance.fr47_wages.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one finance.wage_adjustments row. Secret columns are never included. */
public record WageAdjustmentResponse(
        Long id,
        Long wageRecordId,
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
