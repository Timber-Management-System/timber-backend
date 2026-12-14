package lk.timbertrack.licence.fr08_transport_permit.api.dto;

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
 * Body for create (POST) and update (PUT) of licence.transport_permits.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record TransportPermitRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String permitNo,
        @NotNull(groups = OnCreate.class) Long fellingPermitId,
        Long vehicleId,
        LocalDate validFrom,
        LocalDate validTo,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal maxM3,
        @PositiveOrZero Integer maxLogs,
        @Size(max = 4000) String route,
        @NotNull(groups = OnUpdate.class) Long version) {
}
