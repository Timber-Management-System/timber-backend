package lk.timbertrack.finance.fr46_costing.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one finance.cost_entries row. Secret columns are never included. */
public record CostEntryResponse(
        Long id,
        String sourceType,
        Long sourceId,
        Long processingOrderId,
        String batchNo,
        String category,
        BigDecimal amount,
        LocalDate costDate,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
