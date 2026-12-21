package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.processing_orders.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, order_no, audit columns) are not accepted here.
 */
public record ProcessingOrderRequest(
        @Positive Long machineId,
        @Positive Long speciesId,
        @Positive Long salesOrderId,
        LocalDate plannedDate,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal targetOutputM3,
        @Positive Long supervisorId,
        @Positive Long locationId,
        @Positive Long operatorId,
        @Min(0) @Max(2) Short draftStep,
        @NotNull(groups = OnUpdate.class) Long version) {
}
