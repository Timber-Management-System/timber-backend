package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one procurement.purchase_order_lines row under its parent. The parent id comes from the URL.
 */
public record PurchaseOrderLineRequest(
        @Size(max = 4000) String description,
        Long stockItemId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantity,
        @Size(max = 64) String unit,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal unitPrice) {
}
