package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.stock_take_counts row. Secret columns are never included. */
public record StockTakeCountResponse(
        Long id,
        Long sessionId,
        Long itemId,
        BigDecimal systemM3,
        BigDecimal physicalM3,
        BigDecimal varianceM3,
        BigDecimal variancePct,
        BigDecimal minThresholdM3,
        String decisionReason,
        String status,
        Long countedBy,
        Instant countedAt,
        Long adjustmentId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}

