package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.quotation_lines row. Secret columns are never included. */
public record QuotationLineResponse(
        Long id,
        Long quotationId,
        Long priceListId,
        Long speciesId,
        String grade,
        String size,
        BigDecimal quantityM3,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
