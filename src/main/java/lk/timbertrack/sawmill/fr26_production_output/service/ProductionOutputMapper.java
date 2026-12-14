package lk.timbertrack.sawmill.fr26_production_output.service;

import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputResponse;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionOutput;

/** Plain Java mapping between ProductionOutput and its DTOs. Add a field here when you add a column. */
public final class ProductionOutputMapper {

    private ProductionOutputMapper() {
    }

    public static ProductionOutputResponse toResponse(ProductionOutput e) {
        return new ProductionOutputResponse(
                e.getId(),
                e.getOutputNo(),
                e.getOrderId(),
                e.getBatchNo(),
                e.getProducedOn(),
                e.getShift(),
                e.getTotalM3(),
                e.getRecoveryPct(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProductionOutputRequest r, ProductionOutput e) {
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.batchNo() != null) {
            e.setBatchNo(r.batchNo());
        }
        if (r.producedOn() != null) {
            e.setProducedOn(r.producedOn());
        }
        if (r.shift() != null) {
            e.setShift(r.shift());
        }
        if (r.totalM3() != null) {
            e.setTotalM3(r.totalM3());
        }
        if (r.recoveryPct() != null) {
            e.setRecoveryPct(r.recoveryPct());
        }
    }
}
