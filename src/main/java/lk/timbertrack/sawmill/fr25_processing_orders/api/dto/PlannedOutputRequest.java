package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body for adding one sawmill.planned_outputs row under its parent. The parent id comes from the URL.
 */
public record PlannedOutputRequest(
        @NotBlank @Size(max = 255) String product,
        @Size(max = 64) String size,
        @Digits(integer = 3, fraction = 3) @PositiveOrZero BigDecimal lengthM,
        @Size(max = 16) String grade,
        @Digits(integer = 7, fraction = 2) @PositiveOrZero BigDecimal widthMm,
        @Digits(integer = 7, fraction = 2) @PositiveOrZero BigDecimal thicknessMm,
        @PositiveOrZero Integer quantity,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        Long version) {
}
