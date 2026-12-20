package lk.timbertrack.felling.fr17_log_tags.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** One log: length in metres and mid diameter in cm. On PUT /felling/logs/{id} also the reason (10+ characters). */
public record LogPieceInput(
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("60") BigDecimal length,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("400") BigDecimal diameter,
        @Size(max = 1000) String reason) {
}
