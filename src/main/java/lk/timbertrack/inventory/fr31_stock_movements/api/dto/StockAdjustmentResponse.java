package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.stock_adjustments row. Secret columns are never included. */
public record StockAdjustmentResponse(
        Long id,
        String adjustmentNo,
        Long itemId,
        String type,
        BigDecimal quantityM3,
        String reasonCode,
        String note,
        String status,
        Long requestedBy,
        Long approvedBy,
        Instant approvedAt,
        Long movementId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
