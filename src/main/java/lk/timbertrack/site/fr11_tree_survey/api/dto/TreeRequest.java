package lk.timbertrack.site.fr11_tree_survey.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of site.trees.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record TreeRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String tagNo,
        @NotNull(groups = OnCreate.class) Long lotId,
        Long speciesId,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal girthCm,
        @Digits(integer = 4, fraction = 1) @PositiveOrZero BigDecimal heightM,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal estVolumeM3,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        @Size(max = 64) String condition,
        Boolean isProtected,
        LocalDate surveyedOn,
        Long surveyedBy,
        @NotNull(groups = OnUpdate.class) Long version) {
}
