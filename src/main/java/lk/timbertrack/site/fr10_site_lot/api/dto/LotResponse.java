package lk.timbertrack.site.fr10_site_lot.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one site.lots row. Secret columns are never included. */
public record LotResponse(
        Long id,
        Long siteId,
        String lotNo,
        BigDecimal areaHa,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
