package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.production_output_lines row. Secret columns are never included. */
public record ProductionOutputLineResponse(
        Long id,
        Long outputId,
        String product,
        String grade,
        Integer thicknessMm,
        Integer widthMm,
        BigDecimal lengthM,
        Integer pieces,
        BigDecimal volumeM3,
        Long stockItemId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
