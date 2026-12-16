package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Create or edit a felling permit (frontend FellingPermitInput + draft). A draft needs the permit number, licence,
 * authority and dates; sending it (draft = false) runs every check of "Record felling permit" (BR-02, BR-06).
 * version is optional on an edit: when sent and stale, 409 VERSION_CONFLICT.
 */
public record PermitInput(
        @NotBlank @Size(max = 40) String permitNo,
        @NotBlank @Size(max = 60) String licenceNo,
        @NotBlank @Size(max = 200) String issuedBy,
        @NotNull LocalDate validFrom,
        @NotNull LocalDate validUntil,
        @Size(max = 200) String site,
        List<@NotBlank @Size(max = 60) String> lots,
        List<@NotBlank @Size(max = 100) String> species,
        @Pattern(regexp = "VOLUME|TREES") String quotaType,
        @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal quotaM3,
        @PositiveOrZero Integer quotaTrees,
        List<@Valid SpeciesQuotaInput> speciesQuotas,
        @Size(max = 2000) String notes,
        boolean draft,
        Long version) {

    /** Quota for one species when the permit has more than one. */
    public record SpeciesQuotaInput(@NotBlank String species, @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal quotaM3) {
    }

    public List<String> lotsOrEmpty() {
        return lots == null ? List.of() : lots;
    }

    public List<String> speciesOrEmpty() {
        return species == null ? List.of() : species;
    }

    public List<SpeciesQuotaInput> speciesQuotasOrEmpty() {
        return speciesQuotas == null ? List.of() : speciesQuotas;
    }
}
