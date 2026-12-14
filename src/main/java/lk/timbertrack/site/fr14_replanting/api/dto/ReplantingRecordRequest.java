package lk.timbertrack.site.fr14_replanting.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of site.replanting_records.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ReplantingRecordRequest(
        Long siteId,
        Long lotId,
        Long speciesId,
        @PositiveOrZero Integer seedlings,
        LocalDate plantedOn,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal survivalPct,
        LocalDate checkedOn,
        @Size(max = 4000) String notes,
        @NotNull(groups = OnUpdate.class) Long version) {
}
