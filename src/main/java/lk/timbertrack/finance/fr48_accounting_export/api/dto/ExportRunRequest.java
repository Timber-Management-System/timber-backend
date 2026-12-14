package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.export_runs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ExportRunRequest(
        Long configId,
        LocalDate periodStart,
        LocalDate periodEnd,
        Long fileId,
        @PositiveOrZero Integer rowCount,
        Long rerunOf,
        @NotNull(groups = OnUpdate.class) Long version) {
}
