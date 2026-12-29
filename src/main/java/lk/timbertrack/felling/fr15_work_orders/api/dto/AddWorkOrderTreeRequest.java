package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The tree's tag number (e.g. TREE-2026-000012) or id. */
public record AddWorkOrderTreeRequest(@NotBlank @Size(max = 60) String treeId) {
}
