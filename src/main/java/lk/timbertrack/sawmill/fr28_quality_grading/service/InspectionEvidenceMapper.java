package lk.timbertrack.sawmill.fr28_quality_grading.service;

import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionEvidenceRequest;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionEvidenceResponse;
import lk.timbertrack.sawmill.fr28_quality_grading.domain.InspectionEvidence;

/** Plain Java mapping between InspectionEvidence and its DTOs. Add a field here when you add a column. */
public final class InspectionEvidenceMapper {

    private InspectionEvidenceMapper() {
    }

    public static InspectionEvidenceResponse toResponse(InspectionEvidence e) {
        return new InspectionEvidenceResponse(
                e.getId(),
                e.getInspectionId(),
                e.getFileId(),
                e.getCaption(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(InspectionEvidenceRequest r, InspectionEvidence e) {
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.caption() != null) {
            e.setCaption(r.caption());
        }
    }
}
