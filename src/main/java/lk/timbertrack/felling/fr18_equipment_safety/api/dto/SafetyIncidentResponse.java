package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.time.Instant;

/** What the API returns for one felling.safety_incidents row. Secret columns are never included. */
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
        Long updatedBy) {
}
