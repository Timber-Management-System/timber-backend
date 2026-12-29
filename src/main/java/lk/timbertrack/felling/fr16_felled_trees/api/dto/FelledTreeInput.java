package lk.timbertrack.felling.fr16_felled_trees.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The FR-16 form (frontend FelledTreeInput). The lot, permit and species come from the tree; the volume is worked out
 * from the length and mid diameter (BR-13 Huber). workOrderId is optional. teamId = the team code, coordinator = a
 * person's name from GET /felling/coordinators. A correction (PUT) also needs a reason of 10 characters or more;
 * version, when sent, must match (409 VERSION_CONFLICT).
 */
public record FelledTreeInput(
        @NotNull LocalDate fellingDate,
        String workOrderId,
        String treeRecordId,
        @NotBlank @Size(max = 64) String teamId,
        @NotBlank @Size(max = 255) String coordinator,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("60") BigDecimal actualLength,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("400") BigDecimal actualDiameter,
        @NotNull @Min(1) @Max(30) Integer logCount,
        @Size(max = 2000) String remarks,
        @Size(max = 1000) String reason,
        Long version) {
}
