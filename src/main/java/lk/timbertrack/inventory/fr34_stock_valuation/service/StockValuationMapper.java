package lk.timbertrack.inventory.fr34_stock_valuation.service;

import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationRequest;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationResponse;
import lk.timbertrack.inventory.fr34_stock_valuation.domain.StockValuationSnapshot;

/** Plain Java mapping between StockValuationSnapshot and its DTOs. Add a field here when you add a column. */
public final class StockValuationMapper {

    private StockValuationMapper() {
    }

    public static StockValuationResponse toResponse(StockValuationSnapshot e) {
        return new StockValuationResponse(
                e.getId(),
                e.getSnapshotDate(),
                e.getItemId(),
                e.getLocationId(),
                e.getQuantityM3(),
                e.getUnitCost(),
                e.getValueLkr(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockValuationRequest r, StockValuationSnapshot e) {
        if (r.snapshotDate() != null) {
            e.setSnapshotDate(r.snapshotDate());
        }
        if (r.itemId() != null) {
            e.setItemId(r.itemId());
        }
        if (r.locationId() != null) {
            e.setLocationId(r.locationId());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.unitCost() != null) {
            e.setUnitCost(r.unitCost());
        }
        if (r.valueLkr() != null) {
            e.setValueLkr(r.valueLkr());
        }
    }
}
