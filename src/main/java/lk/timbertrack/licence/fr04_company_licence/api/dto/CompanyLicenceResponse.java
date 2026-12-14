package lk.timbertrack.licence.fr04_company_licence.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.company_licences row. Secret columns are never included. */
public record CompanyLicenceResponse(
        Long id,
        String licenceNo,
        String licenceType,
        String issuingAuthority,
        String holderName,
        LocalDate issuedOn,
        LocalDate expiresOn,
        String status,
        String notes,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
