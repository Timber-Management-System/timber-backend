package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One counted item of a stock take, as the stock take page lists it: the count joined with its item, species,
 * location and the person who counted. Status: VARIANCE (physical differs from system), PENDING_APPROVAL (sent
 * back for a recount), LOW_STOCK (below the minimum), MATCHED.
 */
public record StockTakeLineResponse(
        String id,
        String sessionId,
        String sessionNo,
        String itemCode,
        String speciesAndSize,
        String grade,
        String location,
        BigDecimal systemVolumeM3,
        BigDecimal physicalVolumeM3,
        BigDecimal varianceM3,
        BigDecimal variancePercent,
        BigDecimal minThresholdM3,
        String status,
        String countedBy,
        Instant countedAt,
        String decisionReason,
        String adjustmentId) {
}
