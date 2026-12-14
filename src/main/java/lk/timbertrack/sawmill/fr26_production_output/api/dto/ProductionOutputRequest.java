package lk.timbertrack.sawmill.fr26_production_output.api.dto;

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
 * Body for create (POST) and update (PUT) of sawmill.production_outputs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, output_no, audit columns) are not accepted here.
 */
public record ProductionOutputRequest(
        Long orderId,
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String batchNo,
        LocalDate producedOn,
        @Size(max = 64) String shift,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal totalM3,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal recoveryPct,
        @NotNull(groups = OnUpdate.class) Long version) {
}
