package lk.timbertrack.licence.fr04_company_licence.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of licence.company_licences.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CompanyLicenceRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String licenceNo,
        @Size(max = 64) String licenceType,
        @Size(max = 255) String issuingAuthority,
        @Size(max = 255) String holderName,
        LocalDate issuedOn,
        LocalDate expiresOn,
        @Size(max = 4000) String notes,
        @NotNull(groups = OnUpdate.class) Long version) {
}
