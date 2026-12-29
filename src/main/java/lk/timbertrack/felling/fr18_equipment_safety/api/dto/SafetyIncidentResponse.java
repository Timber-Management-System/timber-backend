package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * What the API returns for one felling.safety_incidents row. Secret columns are never included.
 * {@code history} is the incident's status history (the REPORTED, INVESTIGATE, REQUIRE_ACTION, RESOLVE and CLOSE events);
 * {@code correctiveAction} and {@code resolution} are the notes of the latest REQUIRE_ACTION and RESOLVE steps.
 */
public record SafetyIncidentResponse(
        Long id,
        String incidentNo,
        Long workOrderId,
        Instant occurredAt,
        String type,
        String severity,
        String description,
        Integer injuredCount,
        String status,
        Long reportedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy,
        String location,
        String peopleInvolved,
        String equipmentInvolved,
        String immediateAction,
        String correctiveAction,
        String resolution,
        FieldRecordNames names,
        List<HistoryEntry> history) {

    /** One status step: the event action, who did it, when, and its note. */
    public record HistoryEntry(String action, String by, Instant at, String note) {
    }
}
