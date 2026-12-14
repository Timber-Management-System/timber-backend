package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.machine_downtime.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record MachineDowntimeRequest(
        @NotNull(groups = OnCreate.class) Long machineId,
        Instant startedAt,
        Instant endedAt,
        @Size(max = 64) String reasonCode,
        @Size(max = 4000) String note,
        @NotNull(groups = OnUpdate.class) Long version) {
}
