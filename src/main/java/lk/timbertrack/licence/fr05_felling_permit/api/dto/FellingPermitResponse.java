package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.felling_permits row. Secret columns are never included. */
public record FellingPermitResponse(
        Long id,
        String permitNo,
        Long licenceId,
        Long siteId,
        String issuingOfficer,
        LocalDate issuedOn,
        LocalDate expiresOn,
        String status,
        BigDecimal totalQuotaM3,
        Long approvedBy,
        Instant approvedAt,
        String suspendReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
