package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncidentEvent;

/** Plain Java mapping between SafetyIncidentEvent and its DTOs. Add a field here when you add a column. */
public final class SafetyIncidentEventMapper {

    private SafetyIncidentEventMapper() {
    }

    public static SafetyIncidentEventResponse toResponse(SafetyIncidentEvent e) {
        return new SafetyIncidentEventResponse(
                e.getId(),
                e.getIncidentId(),
                e.getAction(),
                e.getNote(),
                e.getByUser(),
                e.getAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SafetyIncidentEventRequest r, SafetyIncidentEvent e) {
        if (r.action() != null) {
            e.setAction(r.action());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
    }
}
