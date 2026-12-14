package lk.timbertrack.licence.fr05_felling_permit.api.dto;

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
 * Body for create (POST) and update (PUT) of licence.felling_permits.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record FellingPermitRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String permitNo,
        @NotNull(groups = OnCreate.class) Long licenceId,
        Long siteId,
        @Size(max = 255) String issuingOfficer,
        LocalDate issuedOn,
        LocalDate expiresOn,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal totalQuotaM3,
        @Size(max = 4000) String suspendReason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
