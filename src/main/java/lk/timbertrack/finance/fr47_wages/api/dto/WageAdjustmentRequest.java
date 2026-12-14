package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one finance.wage_adjustments row under its parent. The parent id comes from the URL.
 */
public record WageAdjustmentRequest(
        @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @Size(max = 4000) String reason) {
}
