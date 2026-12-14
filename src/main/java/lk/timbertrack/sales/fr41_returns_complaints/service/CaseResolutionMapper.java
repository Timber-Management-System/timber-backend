package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseResolution;

/** Plain Java mapping between CaseResolution and its DTOs. Add a field here when you add a column. */
public final class CaseResolutionMapper {

    private CaseResolutionMapper() {
    }

    public static CaseResolutionResponse toResponse(CaseResolution e) {
        return new CaseResolutionResponse(
                e.getId(),
                e.getCaseId(),
                e.getType(),
                e.getAmount(),
                e.getNote(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CaseResolutionRequest r, CaseResolution e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
    }
}
