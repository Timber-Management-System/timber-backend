package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one inventory.stock_take_counts row under its parent. The parent id comes from the URL.
 */
public record StockTakeCountRequest(
        @NotNull(groups = OnCreate.class) Long itemId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal systemM3,
        @NotNull(groups = OnCreate.class) @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal physicalM3,
        @Digits(integer = 9, fraction = 3) BigDecimal varianceM3,
        @Digits(integer = 3, fraction = 2) BigDecimal variancePct,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal minThresholdM3,
        @Size(max = 1000) String decisionReason,
        Long countedBy,
        Instant countedAt,
        Long adjustmentId) {
}
