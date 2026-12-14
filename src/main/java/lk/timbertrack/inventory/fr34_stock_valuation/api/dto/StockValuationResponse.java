package lk.timbertrack.inventory.fr34_stock_valuation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one inventory.stock_valuation_snapshots row. Secret columns are never included. */
public record StockValuationResponse(
        Long id,
        LocalDate snapshotDate,
        Long itemId,
        Long locationId,
        BigDecimal quantityM3,
        BigDecimal unitCost,
        BigDecimal valueLkr,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
