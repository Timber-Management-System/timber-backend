package lk.timbertrack.sawmill.fr28_quality_grading.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.quality_inspections.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, inspection_no, audit columns) are not accepted here.
 */
public record QualityInspectionRequest(
        Long outputId,
        Instant inspectedAt,
        Long inspectorId,
        @Size(max = 64) String result,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal moisturePct,
        JsonNode defects,
        @Size(max = 255) String gradeAssigned,
        @NotNull(groups = OnUpdate.class) Long version) {
}
