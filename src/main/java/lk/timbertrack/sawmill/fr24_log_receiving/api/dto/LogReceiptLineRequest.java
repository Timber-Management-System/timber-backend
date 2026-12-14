package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sawmill.log_receipt_lines row under its parent. The parent id comes from the URL.
 */
public record LogReceiptLineRequest(
        Long logId,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal lengthM,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal girthCm,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        @Size(max = 64) String grade,
        @Size(max = 64) String condition) {
}
