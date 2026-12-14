package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import java.time.Instant;

/** What the API returns for one procurement.suppliers row. Secret columns are never included. */
public record SupplierResponse(
        Long id,
        String supplierCode,
        String name,
        String category,
        String contactName,
        String phone,
        String email,
        String address,
        String taxNo,
        Integer paymentTermsDays,
        Short rating,
        String status,
        String blockReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
