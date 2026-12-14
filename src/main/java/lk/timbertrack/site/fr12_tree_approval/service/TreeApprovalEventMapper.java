package lk.timbertrack.site.fr12_tree_approval.service;

import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeApprovalEventRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeApprovalEventResponse;
import lk.timbertrack.site.fr12_tree_approval.domain.TreeApprovalEvent;

/** Plain Java mapping between TreeApprovalEvent and its DTOs. Add a field here when you add a column. */
public final class TreeApprovalEventMapper {

    private TreeApprovalEventMapper() {
    }

    public static TreeApprovalEventResponse toResponse(TreeApprovalEvent e) {
        return new TreeApprovalEventResponse(
                e.getId(),
                e.getTreeId(),
                e.getAction(),
                e.getReason(),
                e.getByUser(),
                e.getAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TreeApprovalEventRequest r, TreeApprovalEvent e) {
        if (r.treeId() != null) {
            e.setTreeId(r.treeId());
        }
        if (r.action() != null) {
            e.setAction(r.action());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
