package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.util.List;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.FieldRecordNames;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncident;

/** Plain Java mapping between SafetyIncident and its DTOs. Add a field here when you add a column. */
public final class SafetyIncidentMapper {

    private SafetyIncidentMapper() {
    }

    /**
     * {@code history} is every event of the incident, oldest first; the corrective action and the resolution are the
     * notes of its latest REQUIRE_ACTION and RESOLVE events.
     */
    public static SafetyIncidentResponse toResponse(SafetyIncident e, FieldRecordNames names,
            List<SafetyIncidentResponse.HistoryEntry> history) {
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
                e.getUpdatedBy(),
                e.getLocation(),
                e.getPeopleInvolved(),
                e.getEquipmentInvolved(),
                e.getImmediateAction(),
                latestNote(history, "REQUIRE_ACTION"),
                latestNote(history, "RESOLVE"),
                names,
                history);
    }

    private static String latestNote(List<SafetyIncidentResponse.HistoryEntry> history, String action) {
        String note = null;
        for (SafetyIncidentResponse.HistoryEntry h : history) {
            if (action.equals(h.action())) {
                note = h.note();
            }
        }
        return note;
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
        if (r.location() != null) {
            e.setLocation(r.location());
        }
        if (r.peopleInvolved() != null) {
            e.setPeopleInvolved(r.peopleInvolved());
        }
        if (r.equipmentInvolved() != null) {
            e.setEquipmentInvolved(r.equipmentInvolved());
        }
        if (r.immediateAction() != null) {
            e.setImmediateAction(r.immediateAction());
        }
    }
}
