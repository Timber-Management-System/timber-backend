package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** What the add popup and the detail page send (frontend SpeciesInput). The code cannot change after create. */
public record SpeciesInput(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,12}$", message = "2 to 12 letters, digits, - or _") String code,
        @Size(max = 200) String scientificName,
        @NotBlank @Size(max = 120) String nameEn,
        @Size(max = 120) String nameSi,
        @Size(max = 120) String nameTa,
        @Size(max = 120) String tradeGroup,
        @Positive @DecimalMax("2000") BigDecimal airDryDensity,
        @DecimalMin("0") @DecimalMax("100") BigDecimal yieldTargetPct,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 20) String> allowedGrades,
        boolean protectedSpecies,
        boolean specialPermit,
        @Size(max = 300) String legalReference,
        /** Optional on PUT: when sent and stale, the save is refused with 409 VERSION_CONFLICT. */
        Long version) {
}
