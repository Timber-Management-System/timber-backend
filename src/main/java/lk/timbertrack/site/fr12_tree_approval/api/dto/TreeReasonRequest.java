package lk.timbertrack.site.fr12_tree_approval.api.dto;

import jakarta.validation.constraints.Size;

/** Reject or re-open a tree: a reason of at least 10 characters (BR-09). */
public record TreeReasonRequest(@Size(max = 1000) String reason) {
}
