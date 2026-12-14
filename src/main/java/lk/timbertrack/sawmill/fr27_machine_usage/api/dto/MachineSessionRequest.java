package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.machine_sessions.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record MachineSessionRequest(
        @NotNull(groups = OnCreate.class) Long machineId,
        Long orderId,
        Long operatorId,
        Instant startedAt,
        Instant endedAt,
        @Digits(integer = 4, fraction = 2) @PositiveOrZero BigDecimal runHours,
        @NotNull(groups = OnUpdate.class) Long version) {
}
