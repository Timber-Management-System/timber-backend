package lk.timbertrack.site.fr13_protected_species.service;

import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventResponse;
import lk.timbertrack.site.fr13_protected_species.domain.ProtectedSpeciesEvent;

/** Plain Java mapping between ProtectedSpeciesEvent and its DTOs. Add a field here when you add a column. */
public final class ProtectedSpeciesEventMapper {

    private ProtectedSpeciesEventMapper() {
    }

    public static ProtectedSpeciesEventResponse toResponse(ProtectedSpeciesEvent e) {
        return new ProtectedSpeciesEventResponse(
                e.getId(),
                e.getTreeId(),
                e.getProtectedSpeciesId(),
                e.getEvent(),
                e.getApprovalRef(),
                e.getByUser(),
                e.getAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProtectedSpeciesEventRequest r, ProtectedSpeciesEvent e) {
        if (r.treeId() != null) {
            e.setTreeId(r.treeId());
        }
        if (r.event() != null) {
            e.setEvent(r.event());
        }
        if (r.approvalRef() != null) {
            e.setApprovalRef(r.approvalRef());
        }
    }
}
