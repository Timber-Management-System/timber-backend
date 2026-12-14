package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sawmill.log_receipts.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, receipt_no, audit columns) are not accepted here.
 */
public record LogReceiptRequest(
        Long tripId,
        Long yardLocationId,
        Instant receivedAt,
        Long receivedBy,
        @PositiveOrZero Integer totalLogs,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal totalM3,
        @NotNull(groups = OnUpdate.class) Long version) {
}
