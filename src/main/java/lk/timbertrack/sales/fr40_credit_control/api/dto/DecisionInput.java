package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Approve or reject an override. A rejection needs a note of 10+ characters. */
public record DecisionInput(@NotNull @Pattern(regexp = "APPROVED|REJECTED") String decision, @Size(max = 500) String note) {
}
