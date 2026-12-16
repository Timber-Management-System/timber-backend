package lk.timbertrack.site.fr12_tree_approval.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr12_tree_approval.api.dto.ApprovalTreeView;
import lk.timbertrack.site.fr12_tree_approval.api.dto.ApproveTreeRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.BulkApproveRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.BulkApproveResult;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeReasonRequest;
import lk.timbertrack.site.fr12_tree_approval.service.TreeApprovalService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-12 tree approval (screen S-03.4). Decisions are kept forever (BR-09); a decision is changed by re-opening. */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/tree-approvals")
@Tag(name = "FR-12 Tree approval")
public class TreeApprovalController {

    private final TreeApprovalService service;

    public TreeApprovalController(TreeApprovalService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "The approval queue", description = "Pending first. q = tag, species, site, lot or permit. Filters: status "
            + "(PENDING, APPROVED, REJECTED, PROTECTED, FELLED), siteLotId.")
    public PageResponse<ApprovalTreeView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String status,
            @RequestParam(required = false) Long siteLotId) {
        return service.list(page, status, siteLotId);
    }

    @GetMapping("/{treeId}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "One tree with its checks data and decision history")
    public ApprovalTreeView get(@PathVariable Long treeId) {
        return service.get(treeId);
    }

    @PostMapping("/{treeId}/approve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Approve a tree for felling", description = "422 APPROVAL_CHECKS_FAILED (details.failed), 403 SELF_APPROVAL_NOT_ALLOWED "
            + "(BR-07), 409 NOT_PENDING.")
    public ApprovalTreeView approve(@PathVariable Long treeId, @Validated @RequestBody(required = false) ApproveTreeRequest body) {
        return service.approve(treeId, body);
    }

    @PostMapping("/{treeId}/reject")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Reject a tree with a reason (10+ characters)")
    public ApprovalTreeView reject(@PathVariable Long treeId, @Validated @RequestBody TreeReasonRequest body) {
        return service.reject(treeId, body.reason());
    }

    @PostMapping("/{treeId}/reopen")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Send a rejected, or approved but not felled, tree back to the queue")
    public ApprovalTreeView reopen(@PathVariable Long treeId, @Validated @RequestBody TreeReasonRequest body) {
        return service.reopen(treeId, body.reason());
    }

    @PostMapping("/bulk-approve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Approve many trees; each is checked and saved on its own")
    public BulkApproveResult bulkApprove(@Validated @RequestBody BulkApproveRequest body) {
        return service.bulkApprove(body);
    }
}
