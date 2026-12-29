package lk.timbertrack.site.fr12_tree_approval.api.dto;

import java.util.List;

/** Per tree: approved, or the error code, message and (for APPROVAL_CHECKS_FAILED) the checks that failed. */
public record BulkApproveResult(int approved, int failed, List<Outcome> results) {

    public record Outcome(String id, boolean approved, String code, String message, List<String> failedChecks) {
    }
}
