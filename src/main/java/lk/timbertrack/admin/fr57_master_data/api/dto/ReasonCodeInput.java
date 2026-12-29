package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** One entry of a reason list. The list and the code never change. */
public record ReasonCodeInput(
        @NotNull @Pattern(regexp = "STOCK_ADJUSTMENT|MACHINE_DOWNTIME|TREE_REJECTION|COMPLAINT|RETURN") String list,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,32}$", message = "2 to 32 letters, digits, - or _") String code,
        @NotBlank @Size(max = 160) String reason,
        boolean needsApproval,
        boolean needsPhoto,
        Boolean active,
        Long version) {
}
