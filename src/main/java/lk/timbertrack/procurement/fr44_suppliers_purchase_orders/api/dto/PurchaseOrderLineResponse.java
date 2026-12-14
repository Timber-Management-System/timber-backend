package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one procurement.purchase_order_lines row. Secret columns are never included. */
public record PurchaseOrderLineResponse(
        Long id,
        Long poId,
        String description,
        Long stockItemId,
        BigDecimal quantity,
        String unit,
        BigDecimal unitPrice,
        BigDecimal receivedQty,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
