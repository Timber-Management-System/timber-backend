package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sawmill.production_wastage row under its parent. The parent id comes from the URL.
 */
public record ProductionWastageRequest(
        @Size(max = 64) String type,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        @Size(max = 4000) String disposal) {
}
