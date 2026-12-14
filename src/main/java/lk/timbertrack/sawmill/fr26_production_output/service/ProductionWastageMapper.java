package lk.timbertrack.sawmill.fr26_production_output.service;

import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageResponse;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionWastage;

/** Plain Java mapping between ProductionWastage and its DTOs. Add a field here when you add a column. */
public final class ProductionWastageMapper {

    private ProductionWastageMapper() {
    }

    public static ProductionWastageResponse toResponse(ProductionWastage e) {
        return new ProductionWastageResponse(
                e.getId(),
                e.getOutputId(),
                e.getType(),
                e.getVolumeM3(),
                e.getDisposal(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProductionWastageRequest r, ProductionWastage e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
        if (r.disposal() != null) {
            e.setDisposal(r.disposal());
        }
    }
}
