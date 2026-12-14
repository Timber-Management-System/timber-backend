package lk.timbertrack.inventory.fr34_stock_valuation.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_valuation_snapshots.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record StockValuationRequest(
        @NotNull(groups = OnCreate.class) LocalDate snapshotDate,
        @NotNull(groups = OnCreate.class) Long itemId,
        Long locationId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal unitCost,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal valueLkr,
        @NotNull(groups = OnUpdate.class) Long version) {
}
