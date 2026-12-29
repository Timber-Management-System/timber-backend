package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.Size;

/** Body of deactivate / reactivate. A reason is required to deactivate (FR-57.4). */
public record ReasonRequest(@Size(max = 500) String reason) {
}
