package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.vehicles.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record VehicleRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String regNo,
        @Size(max = 64) String type,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal capacityM3,
        @Size(max = 255) String ownership,
        LocalDate insuranceExpires,
        LocalDate revenueLicExpires,
        @NotNull(groups = OnUpdate.class) Long version) {
}
