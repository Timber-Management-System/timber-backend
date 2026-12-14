package lk.timbertrack.finance.fr46_costing.api.dto;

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
 * Body for create (POST) and update (PUT) of finance.cost_entries.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CostEntryRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String sourceType,
        @NotNull(groups = OnCreate.class) Long sourceId,
        Long processingOrderId,
        @Size(max = 64) String batchNo,
        @Size(max = 64) String category,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amount,
        LocalDate costDate,
        @NotNull(groups = OnUpdate.class) Long version) {
}
