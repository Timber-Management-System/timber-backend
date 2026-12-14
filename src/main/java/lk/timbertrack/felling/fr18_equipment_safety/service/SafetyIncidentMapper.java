package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncident;

/** Plain Java mapping between SafetyIncident and its DTOs. Add a field here when you add a column. */
public final class SafetyIncidentMapper {

    private SafetyIncidentMapper() {
    }

    public static SafetyIncidentResponse toResponse(SafetyIncident e) {
        return new SafetyIncidentResponse(
                e.getId(),
                e.getIncidentNo(),
                e.getWorkOrderId(),
                e.getOccurredAt(),
                e.getType(),
                e.getSeverity(),
                e.getDescription(),
                e.getInjuredCount(),
                e.getStatus(),
                e.getReportedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SafetyIncidentRequest r, SafetyIncident e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.occurredAt() != null) {
            e.setOccurredAt(r.occurredAt());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.severity() != null) {
            e.setSeverity(r.severity());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.injuredCount() != null) {
            e.setInjuredCount(r.injuredCount());
        }
    }
}
