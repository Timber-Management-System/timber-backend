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
                e.getQuantity(),
                e.getVolumeM3(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PlannedOutputRequest r, PlannedOutput e) {
        if (r.product() != null) {
            e.setProduct(r.product());
        }
        if (r.size() != null) {
            e.setSize(r.size());
        }
        if (r.lengthM() != null) {
            e.setLengthM(r.lengthM());
        }
        if (r.quantity() != null) {
            e.setQuantity(r.quantity());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
    }
}
