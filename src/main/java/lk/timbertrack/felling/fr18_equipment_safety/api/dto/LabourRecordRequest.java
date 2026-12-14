package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.labour_records.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record LabourRecordRequest(
        Long workOrderId,
        Long workerId,
        LocalDate workDate,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal hours,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal overtimeHours,
        @Size(max = 255) String task,
        @NotNull(groups = OnUpdate.class) Long version) {
}
