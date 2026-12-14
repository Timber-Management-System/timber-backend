package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_reservations.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record StockReservationRequest(
        @NotNull(groups = OnCreate.class) Long itemId,
        @Size(max = 64) String referenceType,
        Long referenceId,
        Instant expiresAt,
        @NotNull(groups = OnUpdate.class) Long version) {
}
