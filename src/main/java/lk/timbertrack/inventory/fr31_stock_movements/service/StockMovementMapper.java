package lk.timbertrack.inventory.fr31_stock_movements.service;

import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockMovementRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockMovementResponse;
import lk.timbertrack.inventory.fr31_stock_movements.domain.StockMovement;

/** Plain Java mapping between StockMovement and its DTOs. Add a field here when you add a column. */
public final class StockMovementMapper {

    private StockMovementMapper() {
    }

    public static StockMovementResponse toResponse(StockMovement e) {
        return new StockMovementResponse(
                e.getId(),
                e.getMovementNo(),
                e.getItemId(),
                e.getType(),
                e.getFromLocationId(),
                e.getToLocationId(),
                e.getQuantityM3(),
                e.getDirection(),
                e.getReason(),
                e.getReferenceType(),
                e.getReferenceId(),
                e.getStatus(),
                e.getPostedAt(),
                e.getPostedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockMovementRequest r, StockMovement e) {
        if (r.movementNo() != null) {
            e.setMovementNo(r.movementNo());
        }
        if (r.itemId() != null) {
            e.setItemId(r.itemId());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.fromLocationId() != null) {
            e.setFromLocationId(r.fromLocationId());
        }
        if (r.toLocationId() != null) {
            e.setToLocationId(r.toLocationId());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.direction() != null) {
            e.setDirection(r.direction());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
        if (r.referenceType() != null) {
            e.setReferenceType(r.referenceType());
        }
        if (r.referenceId() != null) {
            e.setReferenceId(r.referenceId());
        }
    }
}
