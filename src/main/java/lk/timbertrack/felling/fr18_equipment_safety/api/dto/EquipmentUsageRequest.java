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
 * Body for create (POST) and update (PUT) of felling.equipment_usage.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, audit columns) are not accepted here.
 *
 * <p>The machine is {@code equipmentCode} (or the older free-text {@code equipment}); one of them is required. The hours
 * are worked out from {@code startTime} and {@code endTime} when both are given, otherwise {@code hours} is required.
 * {@code submit: true} sends a draft for approval in the same call.
 */
public record EquipmentUsageRequest(
        @NotNull(groups = OnCreate.class) Long workOrderId,
        @Size(max = 255) String equipment,
        @Pattern(regexp = "CHAINSAW|SKIDDER|TRACTOR|LOADER|CRANE|WINCH|TRUCK|OTHER") String equipmentType,
        @Size(max = 64) String equipmentCode,
        @Size(max = 255) String operatorName,
        LocalTime startTime,
        LocalTime endTime,
        @Digits(integer = 4, fraction = 2) @PositiveOrZero BigDecimal hours,
        @Digits(integer = 6, fraction = 2) @PositiveOrZero BigDecimal fuelLitres,
        @Pattern(regexp = "GOOD|NEEDS_SERVICE|BREAKDOWN") String condition,
        @Size(max = 2000) String notes,
        @NotNull(groups = OnCreate.class) LocalDate usedOn,
        Boolean submit,
        @NotNull(groups = OnUpdate.class) Long version) {
}
