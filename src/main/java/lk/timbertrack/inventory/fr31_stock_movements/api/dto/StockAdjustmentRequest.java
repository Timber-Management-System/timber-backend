package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_adjustments.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, adjustment_no, audit columns) are not accepted here.
 */
public record StockAdjustmentRequest(
        @NotNull(groups = OnCreate.class) Long itemId,
        @Size(max = 64) String type,
        @Digits(integer = 9, fraction = 3) BigDecimal quantityM3,
        @Size(max = 64) String reasonCode,
        @Size(max = 4000) String note,
        Long movementId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
