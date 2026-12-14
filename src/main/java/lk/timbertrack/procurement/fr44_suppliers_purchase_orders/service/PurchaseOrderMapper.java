package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;

/** Plain Java mapping between PurchaseOrder and its DTOs. Add a field here when you add a column. */
public final class PurchaseOrderMapper {

    private PurchaseOrderMapper() {
    }

    public static PurchaseOrderResponse toResponse(PurchaseOrder e) {
        return new PurchaseOrderResponse(
                e.getId(),
                e.getPoNo(),
                e.getSupplierId(),
                e.getOrderDate(),
                e.getExpectedDate(),
                e.getTotalLkr(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getApprovedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PurchaseOrderRequest r, PurchaseOrder e) {
        if (r.supplierId() != null) {
            e.setSupplierId(r.supplierId());
        }
        if (r.orderDate() != null) {
            e.setOrderDate(r.orderDate());
        }
        if (r.expectedDate() != null) {
            e.setExpectedDate(r.expectedDate());
        }
        if (r.totalLkr() != null) {
            e.setTotalLkr(r.totalLkr());
        }
    }
}
