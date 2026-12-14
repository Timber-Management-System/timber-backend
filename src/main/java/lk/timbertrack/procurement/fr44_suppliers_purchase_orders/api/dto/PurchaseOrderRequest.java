package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of procurement.purchase_orders.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, po_no, audit columns) are not accepted here.
 */
public record PurchaseOrderRequest(
        @NotNull(groups = OnCreate.class) Long supplierId,
        LocalDate orderDate,
        LocalDate expectedDate,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal totalLkr,
        @NotNull(groups = OnUpdate.class) Long version) {
}
