package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.maintenance_logs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record MaintenanceLogRequest(
        @NotNull(groups = OnCreate.class) Long vehicleId,
        @PastOrPresent LocalDate serviceDate,
        @Size(max = 64) String type,
        @Size(max = 4000) String description,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal costLkr,
        @PositiveOrZero Integer odometerKm,
        LocalDate nextDueOn,
        @NotNull(groups = OnUpdate.class) Long version) {
}
