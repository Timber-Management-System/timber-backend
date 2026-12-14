package lk.timbertrack.sawmill.fr26_production_output.service;

import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineResponse;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionOutputLine;

/** Plain Java mapping between ProductionOutputLine and its DTOs. Add a field here when you add a column. */
public final class ProductionOutputLineMapper {

    private ProductionOutputLineMapper() {
    }

    public static ProductionOutputLineResponse toResponse(ProductionOutputLine e) {
        return new ProductionOutputLineResponse(
                e.getId(),
                e.getOutputId(),
                e.getProduct(),
                e.getGrade(),
                e.getThicknessMm(),
                e.getWidthMm(),
                e.getLengthM(),
                e.getPieces(),
                e.getVolumeM3(),
                e.getStockItemId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProductionOutputLineRequest r, ProductionOutputLine e) {
        if (r.product() != null) {
            e.setProduct(r.product());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.thicknessMm() != null) {
            e.setThicknessMm(r.thicknessMm());
        }
        if (r.widthMm() != null) {
            e.setWidthMm(r.widthMm());
        }
        if (r.lengthM() != null) {
            e.setLengthM(r.lengthM());
        }
        if (r.pieces() != null) {
            e.setPieces(r.pieces());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
        if (r.stockItemId() != null) {
            e.setStockItemId(r.stockItemId());
        }
    }
}
