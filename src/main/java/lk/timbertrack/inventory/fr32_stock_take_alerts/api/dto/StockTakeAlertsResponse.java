package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Response for GET /api/v1/inventory/stock-take/alerts.
 * Lists stock items below min_threshold_m3 and stock-take counts with a non-zero variance.
 */
public record StockTakeAlertsResponse(
        int lowStockCount,
        int varianceAlertCount,
        List<LowStockItemAlert> lowStockItems,
        List<CountVarianceAlert> varianceAlerts) {

    public record LowStockItemAlert(
            Long itemId,
            String itemCode,
            String itemType,
            String grade,
            Long locationId,
            String locationCode,
            String locationName,
            BigDecimal onHandM3,
            BigDecimal reservedM3,
            BigDecimal availableM3,
            BigDecimal minThresholdM3,
            BigDecimal deficitM3,
            String status) {
    }

    public record CountVarianceAlert(
            Long countId,
            Long sessionId,
            String sessionNo,
            LocalDate countDate,
            String sessionStatus,
            Long itemId,
            String itemCode,
            BigDecimal systemM3,
            BigDecimal physicalM3,
            BigDecimal varianceM3,
            BigDecimal variancePct,
            String status,
            Long adjustmentId,
            Instant countedAt) {
    }
}

