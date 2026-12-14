package lk.timbertrack.licence.fr05_felling_permit.service;

import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentResponse;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitAmendment;

/** Plain Java mapping between PermitAmendment and its DTOs. Add a field here when you add a column. */
public final class PermitAmendmentMapper {

    private PermitAmendmentMapper() {
    }

    public static PermitAmendmentResponse toResponse(PermitAmendment e) {
        return new PermitAmendmentResponse(
                e.getId(),
                e.getPermitId(),
                e.getAmendmentNo(),
                e.getReason(),
                e.getOldValues(),
                e.getNewValues(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PermitAmendmentRequest r, PermitAmendment e) {
        if (r.amendmentNo() != null) {
            e.setAmendmentNo(r.amendmentNo());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
        if (r.oldValues() != null) {
            e.setOldValues(r.oldValues());
        }
        if (r.newValues() != null) {
            e.setNewValues(r.newValues());
        }
    }
}
