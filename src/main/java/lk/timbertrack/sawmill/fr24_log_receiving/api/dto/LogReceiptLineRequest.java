package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Add an identified log. Optional measurements must match the registered log; volume is calculated by the service.
 */
public record LogReceiptLineRequest(
        @NotNull(groups = OnCreate.class) @Positive(groups = OnCreate.class) Long logId,
        @Digits(integer = 3, fraction = 2, groups = OnCreate.class) @PositiveOrZero(groups = OnCreate.class) BigDecimal lengthM,
        @Digits(integer = 5, fraction = 1, groups = OnCreate.class) @PositiveOrZero(groups = OnCreate.class) BigDecimal girthCm,
        @Digits(integer = 9, fraction = 3, groups = OnCreate.class) @PositiveOrZero(groups = OnCreate.class) BigDecimal volumeM3,
        @Size(max = 64, groups = OnCreate.class) String grade,
        @Size(max = 64, groups = OnCreate.class) String condition) {
}
