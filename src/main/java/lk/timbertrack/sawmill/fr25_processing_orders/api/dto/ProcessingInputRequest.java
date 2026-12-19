package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Body for adding one sawmill.processing_inputs row under its parent. The parent id comes from the URL.
 */
public record ProcessingInputRequest(
        @NotNull @Positive Long logId,
        @Digits(integer = 9, fraction = 3) @Positive BigDecimal volumeM3) {
}
