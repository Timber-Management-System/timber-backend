package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.reconciliations.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ReconciliationRequest(
        @NotNull(groups = OnCreate.class) Long tripId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal expectedM3,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal receivedM3,
        @Digits(integer = 9, fraction = 3) BigDecimal differenceM3,
        @Digits(integer = 3, fraction = 2) BigDecimal differencePct,
        @Size(max = 4000) String reason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
