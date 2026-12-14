package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.credit_events.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CreditEventRequest(
        @NotNull(groups = OnCreate.class) Long customerId,
        @Size(max = 64) String event,
        @Size(max = 255) String fromValue,
        @Size(max = 255) String toValue,
        @Size(max = 4000) String note,
        @NotNull(groups = OnUpdate.class) Long version) {
}
