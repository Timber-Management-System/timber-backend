package lk.timbertrack.sales.fr37_pricing.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.price_lists row. Secret columns are never included. */
public record PriceListResponse(
        Long id,
        Long speciesId,
        String grade,
        String size,
        BigDecimal pricePerM3,
        BigDecimal maxDiscountPct,
        LocalDate effectiveFrom,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
