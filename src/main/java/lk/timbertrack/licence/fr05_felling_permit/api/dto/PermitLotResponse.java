package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one licence.permit_lots row. Secret columns are never included. */
public record PermitLotResponse(
        Long id,
        Long permitId,
        Long lotId,
        BigDecimal areaHa,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
