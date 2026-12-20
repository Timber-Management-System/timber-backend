package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.safety_incidents.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, incident_no, audit columns) are not accepted here.
 */
public record SafetyIncidentRequest(
        Long workOrderId,
        @NotNull(groups = OnCreate.class) @PastOrPresent Instant occurredAt,
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String type,
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String severity,
        @NotBlank(groups = OnCreate.class) @Size(max = 4000) String description,
        @PositiveOrZero Integer injuredCount,
        @Size(max = 500) String location,
        @Size(max = 1000) String peopleInvolved,
        @Size(max = 500) String equipmentInvolved,
        @Size(max = 4000) String immediateAction,
        @NotNull(groups = OnUpdate.class) Long version) {
}
