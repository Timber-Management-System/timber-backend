package lk.timbertrack.site.fr12_tree_approval.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of site.tree_approval_events.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record TreeApprovalEventRequest(
        @NotNull(groups = OnCreate.class) Long treeId,
        @Size(max = 64) String action,
        @Size(max = 4000) String reason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
