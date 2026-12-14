package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.work_orders.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, wo_no, audit columns) are not accepted here.
 */
public record WorkOrderRequest(
        Long permitId,
        Long siteId,
        Long teamId,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        @Size(max = 4000) String instructions,
        @NotNull(groups = OnUpdate.class) Long version) {
}
