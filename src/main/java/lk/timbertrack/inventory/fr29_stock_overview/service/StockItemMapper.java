package lk.timbertrack.inventory.fr29_stock_overview.service;

import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.domain.StockItem;

/** Plain Java mapping between StockItem and its DTOs. Add a field here when you add a column. */
public final class StockItemMapper {

    private StockItemMapper() {
    }

    public static StockItemResponse toResponse(StockItem e) {
        return new StockItemResponse(
                e.getId(),
                e.getItemCode(),
                e.getItemType(),
                e.getSpeciesId(),
                e.getGrade(),
                e.getSize(),
                e.getLengthM(),
                e.getLocationId(),
                e.getBatchNo(),
                e.getLogId(),
                e.getOnHandM3(),
                e.getReservedM3(),
                e.getOnHandQty(),
                e.getReservedQty(),
                e.getMinThresholdM3(),
                e.getUnitCost(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockItemRequest r, StockItem e) {
        if (r.itemCode() != null) {
            e.setItemCode(r.itemCode());
        }
        if (r.itemType() != null) {
            e.setItemType(r.itemType());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.size() != null) {
            e.setSize(r.size());
        }
        if (r.lengthM() != null) {
            e.setLengthM(r.lengthM());
        }
        if (r.locationId() != null) {
            e.setLocationId(r.locationId());
        }
        if (r.batchNo() != null) {
            e.setBatchNo(r.batchNo());
        }
        if (r.logId() != null) {
            e.setLogId(r.logId());
        }
        if (r.minThresholdM3() != null) {
            e.setMinThresholdM3(r.minThresholdM3());
        }
        if (r.unitCost() != null) {
            e.setUnitCost(r.unitCost());
        }
    }
}
