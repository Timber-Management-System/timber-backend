package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sawmill.production_output_lines row under its parent. The parent id comes from the URL.
 */
public record ProductionOutputLineRequest(
        @Size(max = 255) String product,
        @Size(max = 64) String grade,
        @PositiveOrZero Integer thicknessMm,
        @PositiveOrZero Integer widthMm,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal lengthM,
        @PositiveOrZero Integer pieces,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        Long stockItemId) {
}
