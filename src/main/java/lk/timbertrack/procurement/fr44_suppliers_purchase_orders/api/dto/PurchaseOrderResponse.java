package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one procurement.purchase_orders row. Secret columns are never included. */
public record PurchaseOrderResponse(
        Long id,
        String poNo,
        Long supplierId,
        LocalDate orderDate,
        LocalDate expectedDate,
        BigDecimal totalLkr,
        String status,
        Long approvedBy,
        Instant approvedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
