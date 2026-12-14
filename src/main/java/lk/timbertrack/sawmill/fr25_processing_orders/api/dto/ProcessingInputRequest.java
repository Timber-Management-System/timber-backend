package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sawmill.processing_inputs row under its parent. The parent id comes from the URL.
 */
public record ProcessingInputRequest(
        Long logId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3) {
}
