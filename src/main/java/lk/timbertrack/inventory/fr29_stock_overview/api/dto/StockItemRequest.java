package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_items.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record StockItemRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String itemCode,
        @Size(max = 64) String itemType,
        Long speciesId,
        @Size(max = 64) String grade,
        @Size(max = 64) String size,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal lengthM,
        Long locationId,
        @Size(max = 64) String batchNo,
        Long logId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal minThresholdM3,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal unitCost,
        @NotNull(groups = OnUpdate.class) Long version) {
}
