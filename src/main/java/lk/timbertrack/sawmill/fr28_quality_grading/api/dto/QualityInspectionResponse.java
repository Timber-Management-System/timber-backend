package lk.timbertrack.sawmill.fr28_quality_grading.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.quality_inspections row. Secret columns are never included. */
public record QualityInspectionResponse(
        Long id,
        String inspectionNo,
        Long outputId,
        Instant inspectedAt,
        Long inspectorId,
        String result,
        BigDecimal moisturePct,
        JsonNode defects,
        String gradeAssigned,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
