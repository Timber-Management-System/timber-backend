package lk.timbertrack.site.fr12_tree_approval.api.dto;

import jakarta.validation.constraints.Size;

/** Approve a tree. {@code approvalRef} = the special approval for a protected species (BR-02), if there is one. */
public record ApproveTreeRequest(@Size(max = 1000) String note, @Size(max = 100) String approvalRef) {
}
