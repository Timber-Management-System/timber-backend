package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.time.Instant;

/** What the API returns for one sales.case_inspections row. Secret columns are never included. */
public record CaseInspectionResponse(
        Long id,
        Long caseId,
        String condition,
        String notes,
        Long inspectedBy,
        Instant inspectedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
