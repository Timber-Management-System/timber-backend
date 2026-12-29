package lk.timbertrack.site.fr11_tree_survey.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Add / edit one surveyed tree (S-03.3). {@code siteLotId} is the FR-10 lot id; {@code species} a species code or
 * name from master data (FR-57). {@code photo} is the photo's file name; the file itself goes to POST /{id}/photo.
 */
public record TreeInput(
        @NotNull Long siteLotId,
        @NotBlank @Size(max = 120) String species,
        @NotNull @Positive @DecimalMax("99999.9") BigDecimal girth,
        @NotNull @Positive @DecimalMax("9999.9") BigDecimal height,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        @Size(max = 255) String photo,
        @Size(max = 1000) String notes,
        Long version) {
}
