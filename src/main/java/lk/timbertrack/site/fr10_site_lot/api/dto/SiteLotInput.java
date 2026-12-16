package lk.timbertrack.site.fr10_site_lot.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Register / edit one lot (S-03.2). The site is found by name, or created when it is new.
 * {@code permit} is a felling permit number (FR-05) the lot is added to; blank = not linked yet.
 * {@code version} is the version the user saw (edit only; leave out to skip the check).
 */
public record SiteLotInput(
        @NotBlank @Size(max = 200) String siteName,
        @NotBlank @Size(max = 50) String lotNumber,
        @NotBlank @Size(max = 60) String district,
        @Size(max = 120) String gnDivision,
        @NotBlank @Size(max = 200) String owner,
        @NotBlank @Pattern(regexp = "STATE|PRIVATE|LEASED") String ownershipType,
        @NotNull @Positive @DecimalMax("99999999.99") BigDecimal area,
        @Size(max = 60) String permit,
        @Size(max = 1000) String accessNotes,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        Long version) {
}
