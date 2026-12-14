package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.cases.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, case_no, audit columns) are not accepted here.
 */
public record SalesCaseRequest(
        @Size(max = 64) String type,
        Long customerId,
        Long invoiceId,
        Long orderId,
        @Size(max = 64) String channel,
        @Size(max = 64) String category,
        @Size(max = 4000) String description,
        Long assignedTo,
        LocalDate dueBy,
        @NotNull(groups = OnUpdate.class) Long version) {
}
