package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of licence.permit_species_quotas.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record QuotaRequest(
        @NotNull(groups = OnCreate.class) Long permitId,
        Long speciesId,
        @PositiveOrZero Integer quotaTrees,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quotaM3,
        @NotNull(groups = OnUpdate.class) Long version) {
}
