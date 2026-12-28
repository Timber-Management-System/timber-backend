package lk.timbertrack.inventory.fr30_stock_by_location.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.locations row. Secret columns are never included. */
public record LocationResponse(
        Long id,
        String code,
        String name,
        String type,
        Long parentId,
        Boolean active,
        BigDecimal capacityM3,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
