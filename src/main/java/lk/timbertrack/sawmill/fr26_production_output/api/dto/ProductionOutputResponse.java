package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sawmill.production_outputs row. Secret columns are never included. */
public record ProductionOutputResponse(
        Long id,
        String outputNo,
        Long orderId,
        String batchNo,
        LocalDate producedOn,
        String shift,
        BigDecimal totalM3,
        BigDecimal recoveryPct,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
