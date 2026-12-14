package lk.timbertrack.sales.fr40_credit_control.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.credit_overrides row. Secret columns are never included. */
public record CreditOverrideResponse(
        Long id,
        Long customerId,
        Long orderId,
        BigDecimal amountLkr,
        String reason,
        String status,
        Long requestedBy,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
