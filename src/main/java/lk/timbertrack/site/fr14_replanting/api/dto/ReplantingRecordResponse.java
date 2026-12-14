package lk.timbertrack.site.fr14_replanting.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one site.replanting_records row. Secret columns are never included. */
public record ReplantingRecordResponse(
        Long id,
        Long siteId,
        Long lotId,
        Long speciesId,
        Integer seedlings,
        LocalDate plantedOn,
        BigDecimal survivalPct,
        LocalDate checkedOn,
        String notes,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
