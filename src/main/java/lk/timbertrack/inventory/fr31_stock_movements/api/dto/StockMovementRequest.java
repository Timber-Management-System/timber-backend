package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_movements.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record StockMovementRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String movementNo,
        @NotNull(groups = OnCreate.class) Long itemId,
        @Size(max = 64) String type,
        Long fromLocationId,
        Long toLocationId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        @PositiveOrZero Short direction,
        @Size(max = 4000) String reason,
        @Size(max = 64) String referenceType,
        Long referenceId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
