package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.fuel_logs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record FuelLogRequest(
        @NotNull(groups = OnCreate.class) Long vehicleId,
        Long tripId,
        @PastOrPresent LocalDate filledOn,
        @Digits(integer = 6, fraction = 2) @PositiveOrZero BigDecimal litres,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal costLkr,
        @PositiveOrZero Integer odometerKm,
        @NotNull(groups = OnUpdate.class) Long version) {
}
