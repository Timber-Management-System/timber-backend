package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.labour_records.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, audit columns) are not accepted here.
 *
 * <p>The worker is {@code workerId}, or {@code workerCode} (the employee number), or, for a casual worker without one,
 * {@code workerName}. The hours come from {@code startTime} and {@code endTime} when both are given; ABSENT and LEAVE
 * record no hours. Otherwise {@code hours} is required. {@code submit: true} sends a draft for approval in the same call.
 */
public record LabourRecordRequest(
        @NotNull(groups = OnCreate.class) Long workOrderId,
        Long workerId,
        @Size(max = 64) String workerCode,
        @Size(max = 255) String workerName,
        @Pattern(regexp = "FELLER|CHAINSAW_OPERATOR|MACHINE_OPERATOR|HELPER|DRIVER|SUPERVISOR|OTHER") String role,
        @Pattern(regexp = "PRESENT|HALF_DAY|ABSENT|LEAVE") String attendance,
        @NotNull(groups = OnCreate.class) LocalDate workDate,
        LocalTime startTime,
        LocalTime endTime,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal hours,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal overtimeHours,
        @Size(max = 255) String task,
        @Size(max = 2000) String notes,
        Boolean submit,
        @NotNull(groups = OnUpdate.class) Long version) {
}
