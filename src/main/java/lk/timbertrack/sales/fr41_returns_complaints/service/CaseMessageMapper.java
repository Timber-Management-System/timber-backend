package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseMessage;

/** Plain Java mapping between CaseMessage and its DTOs. Add a field here when you add a column. */
public final class CaseMessageMapper {

    private CaseMessageMapper() {
    }

    public static CaseMessageResponse toResponse(CaseMessage e) {
        return new CaseMessageResponse(
                e.getId(),
                e.getCaseId(),
                e.getAuthorId(),
                e.getInternal(),
                e.getBody(),
                e.getSentAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CaseMessageRequest r, CaseMessage e) {
        if (r.internal() != null) {
            e.setInternal(r.internal());
        }
        if (r.body() != null) {
            e.setBody(r.body());
        }
    }
}
