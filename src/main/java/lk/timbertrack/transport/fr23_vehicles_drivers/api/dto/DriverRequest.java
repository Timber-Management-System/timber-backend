package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.drivers.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record DriverRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String driverCode,
        @Size(max = 255) String fullName,
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String licenceNo,
        LocalDate licenceExpires,
        @Size(max = 32) @Pattern(regexp = "^[0-9+() -]*$", message = "must contain only phone characters") String phone,
        @PositiveOrZero Long userId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
