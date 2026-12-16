package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeCount;

/** Plain Java mapping between StockTakeCount and its DTOs. Add a field here when you add a column. */
public final class StockTakeCountMapper {

    private StockTakeCountMapper() {
    }

    public static StockTakeCountResponse toResponse(StockTakeCount e) {
        return new StockTakeCountResponse(
                e.getId(),
                e.getSessionId(),
                e.getItemId(),
                e.getSystemM3(),
                e.getPhysicalM3(),
                e.getVarianceM3(),
                e.getVariancePct(),
                e.getMinThresholdM3(),
                e.getDecisionReason(),
                e.getStatus(),
                e.getCountedBy(),
                e.getCountedAt(),
                e.getAdjustmentId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(StockTakeCountRequest r, StockTakeCount e) {
        if (r.itemId() != null) {
            e.setItemId(r.itemId());
        }
        if (r.systemM3() != null) {
            e.setSystemM3(r.systemM3());
        }
        if (r.physicalM3() != null) {
            e.setPhysicalM3(r.physicalM3());
        }
        if (r.varianceM3() != null) {
            e.setVarianceM3(r.varianceM3());
        }
        if (r.variancePct() != null) {
            e.setVariancePct(r.variancePct());
        }
        if (r.minThresholdM3() != null) {
            e.setMinThresholdM3(r.minThresholdM3());
        }
        if (r.decisionReason() != null) {
            e.setDecisionReason(r.decisionReason());
        }
        if (r.countedBy() != null) {
            e.setCountedBy(r.countedBy());
        }
        if (r.countedAt() != null) {
            e.setCountedAt(r.countedAt());
        }
        if (r.adjustmentId() != null) {
            e.setAdjustmentId(r.adjustmentId());
        }
    }
}
