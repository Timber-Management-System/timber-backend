package lk.timbertrack.felling.fr16_felled_trees.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.felled_trees.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record FelledTreeRequest(
        @NotNull(groups = OnCreate.class) Long workOrderId,
        Long treeId,
        Long speciesId,
        LocalDate felledOn,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal stumpDiamCm,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal totalVolumeM3,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        UUID clientUuid,
        @NotNull(groups = OnUpdate.class) Long version) {
}
