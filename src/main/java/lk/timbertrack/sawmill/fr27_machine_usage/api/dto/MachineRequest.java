package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.machines.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record MachineRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String machineCode,
        @Size(max = 255) String name,
        @Size(max = 64) String type,
        @Digits(integer = 6, fraction = 2) @PositiveOrZero BigDecimal capacityM3Hr,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal hourlyCost,
        @NotNull(groups = OnUpdate.class) Long version) {
}
