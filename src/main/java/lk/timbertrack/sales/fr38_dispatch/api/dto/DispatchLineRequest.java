package lk.timbertrack.sales.fr38_dispatch.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.dispatch_lines row under its parent. The parent id comes from the URL.
 */
public record DispatchLineRequest(
        Long orderLineId,
        Long stockItemId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        Long movementId) {
}
