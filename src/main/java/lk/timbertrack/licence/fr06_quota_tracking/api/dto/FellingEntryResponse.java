package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.felling_entries row. Secret columns are never included. */
public record FellingEntryResponse(
        Long id,
        Long permitId,
        Long speciesId,
        Long felledTreeId,
        BigDecimal volumeM3,
        LocalDate felledOn,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
