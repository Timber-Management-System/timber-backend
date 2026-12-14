package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.teams.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record TeamRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String teamCode,
        @Size(max = 255) String name,
        Long leaderUserId,
        Boolean active,
        @NotNull(groups = OnUpdate.class) Long version) {
}
