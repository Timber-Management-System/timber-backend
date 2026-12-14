package lk.timbertrack.site.fr12_tree_approval.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.site.fr12_tree_approval.service.TreeApprovalExtrasService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-12 Tree approval: report, search, print and workflow endpoints (see TreeApprovalExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-12 Tree approval")
public class TreeApprovalExtrasController {

    private final TreeApprovalExtrasService service;

    public TreeApprovalExtrasController(TreeApprovalExtrasService service) {
        this.service = service;
    }

    @PostMapping("/site-tree/tree-approvals/{treeId}/approve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Approve a surveyed tree for felling: tree PENDING_APPROVAL to APPROVED, insert a tree_approval_events row", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-12 is done.")
    public JsonNode approve(@PathVariable Long treeId, @RequestBody(required = false) JsonNode body) {
        return service.approve(treeId, body);
    }

    @PostMapping("/site-tree/tree-approvals/{treeId}/reject")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Reject a tree with a reason and insert a tree_approval_events row", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-12 is done.")
    public JsonNode reject(@PathVariable Long treeId, @RequestBody(required = false) JsonNode body) {
        return service.reject(treeId, body);
    }

    @PostMapping("/site-tree/tree-approvals/bulk-approve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Approve many trees in one request (list of tree ids and versions)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-12 is done.")
    public JsonNode bulkApprove(@RequestBody(required = false) JsonNode body) {
        return service.bulkApprove(body);
    }
}
