package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.workers.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record WorkerRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String workerCode,
        @Size(max = 255) String fullName,
        Long teamId,
        @Size(max = 255) String role,
        @Pattern(regexp = "FELLING|TRANSPORT|SAWMILL|YARD", message = "must be FELLING, TRANSPORT, SAWMILL or YARD") String crew,
        @Size(max = 255) String site,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal dailyRate,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal overtimeRate,
        @Size(max = 255) String bankName,
        @NotNull(groups = OnUpdate.class) Long version) {
}
