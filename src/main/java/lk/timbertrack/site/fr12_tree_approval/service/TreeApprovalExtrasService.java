package lk.timbertrack.site.fr12_tree_approval.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-12 Tree approval: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-12 developer. Read README.md in this folder first.
 */
@Service
public class TreeApprovalExtrasService {

    /**
     * POST /site-tree/tree-approvals/{treeId}/approve
     * Approve a surveyed tree for felling: tree PENDING_APPROVAL to APPROVED, insert a tree_approval_events row. BR-07 maker-checker. BR-02: protected trees need an approval reference.
     * Business rules: BR-02, BR-07.
     * TODO(FR-12): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode approve(Long treeId, JsonNode body) {
        throw new NotImplementedYetException("FR-12", "POST /site-tree/tree-approvals/{treeId}/approve");
    }

    /**
     * POST /site-tree/tree-approvals/{treeId}/reject
     * Reject a tree with a reason and insert a tree_approval_events row.
     * TODO(FR-12): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode reject(Long treeId, JsonNode body) {
        throw new NotImplementedYetException("FR-12", "POST /site-tree/tree-approvals/{treeId}/reject");
    }

    /**
     * POST /site-tree/tree-approvals/bulk-approve
     * Approve many trees in one request (list of tree ids and versions).
     * TODO(FR-12): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode bulkApprove(JsonNode body) {
        throw new NotImplementedYetException("FR-12", "POST /site-tree/tree-approvals/bulk-approve");
    }
}
