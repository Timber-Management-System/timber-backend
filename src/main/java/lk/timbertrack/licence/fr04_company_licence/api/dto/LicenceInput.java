package lk.timbertrack.licence.fr04_company_licence.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Create or correct a company licence (frontend CompanyLicenceFormData). reason is required to correct (FR-04.3).
 * version is optional on a correction: when sent and stale, 409 VERSION_CONFLICT.
 */
public record LicenceInput(
        @NotBlank @Size(max = 60) String licenceNumber,
        @NotBlank @Pattern(regexp = "TIMBER_DEALER|SAWMILL|TRANSPORT|ENVIRONMENTAL|TRADE") String licenceType,
        @NotBlank @Size(max = 200) String issuingAuthority,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate expiryDate,
        @Size(max = 2000) String remarks,
        @Size(max = 500) String reason,
        Long version) {
}
