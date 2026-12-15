package lk.timbertrack.site.fr12_tree_approval.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Approve many trees: each one is checked and saved on its own, so one failure does not stop the rest. */
public record BulkApproveRequest(@NotEmpty @Size(max = 200) List<Long> treeIds, @Size(max = 1000) String note) {
}
