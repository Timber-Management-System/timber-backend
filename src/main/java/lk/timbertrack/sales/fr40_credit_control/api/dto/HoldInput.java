package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Put a customer on credit hold (true) or release them (false), with a reason (10+ characters). */
public record HoldInput(@NotNull Boolean onHold, @Size(max = 500) String reason) {
}
