package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.accounting_config.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 */
public record AccountingConfigRequest(
    @Size(max = 64) String targetFormat,
    @Min(1) @Max(31) Integer periodCloseDay,
    Boolean active,
    @Size(max = 32) String accountingSystem,
    @Size(max = 32) String exportMode,
    List<@Size(max = 32) String> scopes,
    LocalDate periodStart,
    LocalDate periodEnd,
    @Size(max = 32) String schedule,
    @NotNull(groups = OnUpdate.class) Long version) {
}
