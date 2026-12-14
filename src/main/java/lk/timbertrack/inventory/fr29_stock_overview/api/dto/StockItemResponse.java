package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.stock_items row. Secret columns are never included. */
public record StockItemResponse(
        Long id,
        String itemCode,
        String itemType,
        Long speciesId,
        String grade,
        String size,
        BigDecimal lengthM,
        Long locationId,
        String batchNo,
        Long logId,
        BigDecimal onHandM3,
        BigDecimal reservedM3,
        Integer onHandQty,
        Integer reservedQty,
        BigDecimal minThresholdM3,
        BigDecimal unitCost,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
