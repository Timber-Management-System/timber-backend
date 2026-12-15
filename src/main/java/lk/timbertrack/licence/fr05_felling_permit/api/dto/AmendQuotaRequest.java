package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** S-18.3 amend the quota: never below what is already felled, with the authority's reference and a reason (BR-09). */
public record AmendQuotaRequest(
        @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal newQuotaM3,
        @NotNull LocalDate effectiveFrom,
        @NotBlank @Size(max = 100) String authorityRef,
        @Size(max = 1000) String reason,
        @Size(max = 255) String documentName) {
}
