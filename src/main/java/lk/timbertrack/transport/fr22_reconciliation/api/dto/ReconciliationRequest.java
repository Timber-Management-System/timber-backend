package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.reconciliations.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, differenceM3, differencePct, audit columns) are derived by the server.
 */
public record ReconciliationRequest(
        @NotNull(groups = OnCreate.class) Long tripId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero @DecimalMax("999999999.999") BigDecimal expectedM3,
        @NotNull(groups = OnCreate.class) @Digits(integer = 9, fraction = 3) @PositiveOrZero @DecimalMax("999999999.999") BigDecimal receivedM3,
        @Digits(integer = 9, fraction = 3) BigDecimal differenceM3,
        @Digits(integer = 3, fraction = 2) BigDecimal differencePct,
        @PositiveOrZero @Max(100000) Integer loadedLogs,
        @PositiveOrZero @Max(100000) Integer receivedLogs,
        @PositiveOrZero @Max(100000) Integer missingLogs,
        @Pattern(regexp = "MISSING_IN_TRANSIT|QR_DAMAGED|VOLUME_MISMATCH|OTHER",
                message = "must be one of MISSING_IN_TRANSIT, QR_DAMAGED, VOLUME_MISMATCH, OTHER")
        @Size(max = 64) String investigationCategory,
        @Size(max = 4000) String investigationNote,
        @Size(max = 4000) String reason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
