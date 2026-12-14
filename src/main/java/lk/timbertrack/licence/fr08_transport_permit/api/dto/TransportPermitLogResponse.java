package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one licence.transport_permit_logs row. Secret columns are never included. */
public record TransportPermitLogResponse(
        Long id,
        Long transportPermitId,
        Long logId,
        BigDecimal volumeM3,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
