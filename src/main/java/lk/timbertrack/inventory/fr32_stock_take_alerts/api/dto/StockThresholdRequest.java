package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** The minimum level (m³) below which a stock item is reported as low. */
public record StockThresholdRequest(@NotNull @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal minThresholdM3) {
}
