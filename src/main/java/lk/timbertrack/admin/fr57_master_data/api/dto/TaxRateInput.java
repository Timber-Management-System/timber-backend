package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** A new tax rate (S-12.10). A rate is never edited: add another one with a later effective date. */
public record TaxRateInput(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 120) String name,
        @NotNull @Pattern(regexp = "VAT|LEVY|OTHER") String taxType,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal ratePct,
        @NotNull @Pattern(regexp = "LOCAL_SALES|EXPORT_SALES") String appliesTo,
        @NotNull LocalDate effectiveFrom) {
}
