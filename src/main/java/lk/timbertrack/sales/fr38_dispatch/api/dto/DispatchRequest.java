package lk.timbertrack.sales.fr38_dispatch.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.dispatches.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, dispatch_no, audit columns) are not accepted here.
 */
public record DispatchRequest(
        @NotNull(groups = OnCreate.class) Long orderId,
        LocalDate dispatchDate,
        Long vehicleId,
        @Size(max = 255) String driverName,
        @Size(max = 255) String receivedBy,
        Instant deliveredAt,
        @NotNull(groups = OnUpdate.class) Long version) {
}
