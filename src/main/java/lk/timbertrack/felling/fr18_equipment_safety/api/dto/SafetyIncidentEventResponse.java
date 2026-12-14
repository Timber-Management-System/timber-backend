package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.time.Instant;

/** What the API returns for one felling.safety_incident_events row. Secret columns are never included. */
public record SafetyIncidentEventResponse(
        Long id,
        Long incidentId,
        String action,
        String note,
        Long byUser,
        Instant at,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
