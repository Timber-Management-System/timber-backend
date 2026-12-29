package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** S-18.17: ask to let one order through over the credit limit (BR-08). The reason is checked by BR-09 (10+ characters). */
public record OverrideInput(@NotBlank @Size(max = 40) String customerCode, @NotBlank @Size(max = 40) String orderRef,
        @Size(max = 500) String reason) {
}
