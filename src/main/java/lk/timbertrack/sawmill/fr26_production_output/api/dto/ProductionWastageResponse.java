package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.production_wastage row. Secret columns are never included. */
public record ProductionWastageResponse(
        Long id,
        Long outputId,
        String type,
        BigDecimal volumeM3,
        String disposal,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
