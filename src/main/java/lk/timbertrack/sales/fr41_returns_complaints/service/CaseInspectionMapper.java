package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseInspection;

/** Plain Java mapping between CaseInspection and its DTOs. Add a field here when you add a column. */
public final class CaseInspectionMapper {

    private CaseInspectionMapper() {
    }

    public static CaseInspectionResponse toResponse(CaseInspection e) {
        return new CaseInspectionResponse(
                e.getId(),
                e.getCaseId(),
                e.getCondition(),
                e.getNotes(),
                e.getInspectedBy(),
                e.getInspectedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CaseInspectionRequest r, CaseInspection e) {
        if (r.condition() != null) {
            e.setCondition(r.condition());
        }
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
        if (r.inspectedBy() != null) {
            e.setInspectedBy(r.inspectedBy());
        }
        if (r.inspectedAt() != null) {
            e.setInspectedAt(r.inspectedAt());
        }
    }
}
