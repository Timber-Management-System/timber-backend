package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.transport_permits row. Secret columns are never included. */
public record TransportPermitResponse(
        Long id,
        String permitNo,
        Long fellingPermitId,
        Long vehicleId,
        LocalDate validFrom,
        LocalDate validTo,
        BigDecimal maxM3,
        Integer maxLogs,
        String route,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
