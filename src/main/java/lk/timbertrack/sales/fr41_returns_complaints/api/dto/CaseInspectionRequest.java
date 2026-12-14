package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.case_inspections row under its parent. The parent id comes from the URL.
 */
public record CaseInspectionRequest(
        @Size(max = 64) String condition,
        @Size(max = 4000) String notes,
        Long inspectedBy,
        Instant inspectedAt) {
}
