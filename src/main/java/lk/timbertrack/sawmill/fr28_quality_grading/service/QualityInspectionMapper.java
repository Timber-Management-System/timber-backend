package lk.timbertrack.sawmill.fr28_quality_grading.service;

import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.QualityInspectionRequest;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.QualityInspectionResponse;
import lk.timbertrack.sawmill.fr28_quality_grading.domain.QualityInspection;

/** Plain Java mapping between QualityInspection and its DTOs. Add a field here when you add a column. */
public final class QualityInspectionMapper {

    private QualityInspectionMapper() {
    }

    public static QualityInspectionResponse toResponse(QualityInspection e) {
        return new QualityInspectionResponse(
                e.getId(),
                e.getInspectionNo(),
                e.getOutputId(),
                e.getInspectedAt(),
                e.getInspectorId(),
                e.getResult(),
                e.getMoisturePct(),
                e.getDefects(),
                e.getGradeAssigned(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(QualityInspectionRequest r, QualityInspection e) {
        if (r.outputId() != null) {
            e.setOutputId(r.outputId());
        }
        if (r.inspectedAt() != null) {
            e.setInspectedAt(r.inspectedAt());
        }
        if (r.inspectorId() != null) {
            e.setInspectorId(r.inspectorId());
        }
        if (r.result() != null) {
            e.setResult(r.result());
        }
        if (r.moisturePct() != null) {
            e.setMoisturePct(r.moisturePct());
        }
        if (r.defects() != null) {
            e.setDefects(r.defects());
        }
        if (r.gradeAssigned() != null) {
            e.setGradeAssigned(r.gradeAssigned());
        }
    }
}
