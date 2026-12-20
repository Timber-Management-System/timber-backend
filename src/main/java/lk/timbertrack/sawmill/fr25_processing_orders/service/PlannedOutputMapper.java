package lk.timbertrack.sawmill.fr25_processing_orders.service;

import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.PlannedOutput;

/** Plain Java mapping between PlannedOutput and its DTOs. Add a field here when you add a column. */
public final class PlannedOutputMapper {

    private PlannedOutputMapper() {
    }

    public static PlannedOutputResponse toResponse(PlannedOutput e) {
        return new PlannedOutputResponse(
                e.getId(),
                e.getOrderId(),
                e.getProduct(),
                e.getSize(),
                e.getLengthM(),
                e.getGrade(),
                e.getWidthMm(),
                e.getThicknessMm(),
                e.getQuantity(),
                e.getVolumeM3(),
                e.isVoided(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

}
