package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one licence.permit_species_quotas row under its parent. The parent id comes from the URL.
 */
public record PermitSpeciesQuotaRequest(
        Long speciesId,
        @PositiveOrZero Integer quotaTrees,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quotaM3) {
}
