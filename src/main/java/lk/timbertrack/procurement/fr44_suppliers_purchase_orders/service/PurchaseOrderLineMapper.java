package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;

/** Plain Java mapping between PurchaseOrderLine and its DTOs. Add a field here when you add a column. */
public final class PurchaseOrderLineMapper {

    private PurchaseOrderLineMapper() {
    }

    public static PurchaseOrderLineResponse toResponse(PurchaseOrderLine e) {
        return new PurchaseOrderLineResponse(
                e.getId(),
                e.getPoId(),
                e.getDescription(),
                e.getStockItemId(),
                e.getQuantity(),
                e.getUnit(),
                e.getUnitPrice(),
                e.getReceivedQty(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PurchaseOrderLineRequest r, PurchaseOrderLine e) {
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.stockItemId() != null) {
            e.setStockItemId(r.stockItemId());
        }
        if (r.quantity() != null) {
            e.setQuantity(r.quantity());
        }
        if (r.unit() != null) {
            e.setUnit(r.unit());
        }
        if (r.unitPrice() != null) {
            e.setUnitPrice(r.unitPrice());
        }
    }
}
