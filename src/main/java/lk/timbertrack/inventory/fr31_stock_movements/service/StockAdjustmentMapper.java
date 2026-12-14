package lk.timbertrack.inventory.fr31_stock_movements.service;

import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentResponse;
import lk.timbertrack.inventory.fr31_stock_movements.domain.StockAdjustment;

/** Plain Java mapping between StockAdjustment and its DTOs. Add a field here when you add a column. */
public final class StockAdjustmentMapper {

    private StockAdjustmentMapper() {
    }

    public static StockAdjustmentResponse toResponse(StockAdjustment e) {
        return new StockAdjustmentResponse(
                e.getId(),
                e.getAdjustmentNo(),
                e.getItemId(),
                e.getType(),
                e.getQuantityM3(),
                e.getReasonCode(),
                e.getNote(),
                e.getStatus(),
                e.getRequestedBy(),
                e.getApprovedBy(),
                e.getApprovedAt(),
                e.getMovementId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockAdjustmentRequest r, StockAdjustment e) {
        if (r.itemId() != null) {
            e.setItemId(r.itemId());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.reasonCode() != null) {
            e.setReasonCode(r.reasonCode());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
        if (r.movementId() != null) {
            e.setMovementId(r.movementId());
        }
    }
}
