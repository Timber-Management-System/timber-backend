package lk.timbertrack.sawmill.fr28_quality_grading.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sawmill.inspection_evidence row under its parent. The parent id comes from the URL.
 */
public record InspectionEvidenceRequest(
        Long fileId,
        @Size(max = 4000) String caption) {
}
