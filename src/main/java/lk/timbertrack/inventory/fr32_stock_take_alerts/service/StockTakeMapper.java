package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeSession;

/** Plain Java mapping between StockTakeSession and its DTOs. Add a field here when you add a column. */
public final class StockTakeMapper {

    private StockTakeMapper() {
    }

    public static StockTakeResponse toResponse(StockTakeSession e) {
        return new StockTakeResponse(
                e.getId(),
                e.getSessionNo(),
                e.getLocationId(),
                e.getCountDate(),
                e.getStatus(),
                e.getStartedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockTakeRequest r, StockTakeSession e) {
        if (r.locationId() != null) {
            e.setLocationId(r.locationId());
        }
        if (r.countDate() != null) {
            e.setCountDate(r.countDate());
        }
    }
}
