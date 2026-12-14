package lk.timbertrack.sales.fr38_dispatch.service;

import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineResponse;
import lk.timbertrack.sales.fr38_dispatch.domain.DispatchLine;

/** Plain Java mapping between DispatchLine and its DTOs. Add a field here when you add a column. */
public final class DispatchLineMapper {

    private DispatchLineMapper() {
    }

    public static DispatchLineResponse toResponse(DispatchLine e) {
        return new DispatchLineResponse(
                e.getId(),
                e.getDispatchId(),
                e.getOrderLineId(),
                e.getStockItemId(),
                e.getQuantityM3(),
                e.getMovementId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(DispatchLineRequest r, DispatchLine e) {
        if (r.orderLineId() != null) {
            e.setOrderLineId(r.orderLineId());
        }
        if (r.stockItemId() != null) {
            e.setStockItemId(r.stockItemId());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.movementId() != null) {
            e.setMovementId(r.movementId());
        }
    }
}
