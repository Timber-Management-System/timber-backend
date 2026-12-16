package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of inventory.stock_take_sessions.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, session_no, audit columns) are not accepted here.
 */
public record StockTakeRequest(
        @NotNull(groups = OnCreate.class) Long locationId,
        @NotNull(groups = OnCreate.class) LocalDate countDate,
        @NotNull(groups = OnUpdate.class) Long version) {
}
