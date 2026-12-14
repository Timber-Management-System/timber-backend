package lk.timbertrack.site.fr12_tree_approval.api.dto;

import java.time.Instant;

/** What the API returns for one site.tree_approval_events row. Secret columns are never included. */
public record TreeApprovalEventResponse(
        Long id,
        Long treeId,
        String action,
        String reason,
        Long byUser,
        Instant at,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
