package lk.timbertrack.felling.fr17_log_tags.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one felling.logs row. Secret columns are never included. */
public record TimberLogResponse(
        Long id,
        String logNo,
        Long felledTreeId,
        Long speciesId,
        BigDecimal lengthM,
        BigDecimal smallEndCm,
        BigDecimal largeEndCm,
        BigDecimal midGirthCm,
        BigDecimal volumeM3,
        String grade,
        String qrCode,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
