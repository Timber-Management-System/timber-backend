package lk.timbertrack.inventory.fr29_stock_overview.service;

import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockReservationRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockReservationResponse;
import lk.timbertrack.inventory.fr29_stock_overview.domain.StockReservation;

/** Plain Java mapping between StockReservation and its DTOs. Add a field here when you add a column. */
public final class StockReservationMapper {

    private StockReservationMapper() {
    }

    public static StockReservationResponse toResponse(StockReservation e) {
        return new StockReservationResponse(
                e.getId(),
                e.getItemId(),
                e.getReferenceType(),
                e.getReferenceId(),
                e.getReservedM3(),
                e.getStatus(),
                e.getExpiresAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockReservationRequest r, StockReservation e) {
        if (r.itemId() != null) {
            e.setItemId(r.itemId());
        }
        if (r.referenceType() != null) {
            e.setReferenceType(r.referenceType());
        }
        if (r.referenceId() != null) {
            e.setReferenceId(r.referenceId());
        }
        if (r.expiresAt() != null) {
            e.setExpiresAt(r.expiresAt());
        }
    }
}
