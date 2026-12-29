package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one felling.safety_incident_events row under its parent. The parent id comes from the URL.
 */
public record SafetyIncidentEventRequest(
        @Size(max = 64) String action,
        @NotBlank(groups = OnCreate.class) @Size(max = 4000) String note) {
}
