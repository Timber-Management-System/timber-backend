package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.quotations row. Secret columns are never included. */
public record QuotationResponse(
        Long id,
        String quoteNo,
        Long customerId,
        LocalDate quoteDate,
        LocalDate validUntil,
        BigDecimal discountPct,
        BigDecimal totalLkr,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
