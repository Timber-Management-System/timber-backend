package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** S-23.6 Approve or reject a proposed resolution. A rejection needs a note of 10+ characters. */
public record CaseDecisionInput(@NotNull @Pattern(regexp = "APPROVED|REJECTED") String decision, @Size(max = 1000) String note) {
}
