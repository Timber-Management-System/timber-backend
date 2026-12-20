package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Records to approve, usually a whole week. */
public record WageApproveInput(@NotEmpty @Size(max = 500) List<String> ids) {
}
