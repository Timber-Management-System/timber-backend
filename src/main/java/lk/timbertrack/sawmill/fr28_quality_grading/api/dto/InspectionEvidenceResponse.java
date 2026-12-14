package lk.timbertrack.sawmill.fr28_quality_grading.api.dto;

import java.time.Instant;

/** What the API returns for one sawmill.inspection_evidence row. Secret columns are never included. */
public record InspectionEvidenceResponse(
        Long id,
        Long inspectionId,
        Long fileId,
        String caption,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
