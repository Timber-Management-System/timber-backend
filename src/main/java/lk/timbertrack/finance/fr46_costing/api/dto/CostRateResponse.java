package lk.timbertrack.finance.fr46_costing.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one finance.cost_rates row. Secret columns are never included. */
public record CostRateResponse(
        Long id,
        String rateType,
        BigDecimal value,
        LocalDate effectiveFrom,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
