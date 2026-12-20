package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** A new credit limit in LKR (0 = cash only), with a reason (10+ characters). Range checked by the service (INVALID_LIMIT). */
public record LimitInput(@NotNull BigDecimal creditLimit, @Size(max = 500) String reason) {
}
