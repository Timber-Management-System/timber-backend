package lk.timbertrack.felling.fr16_felled_trees.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** What the API returns for one felling.felled_trees row. Secret columns are never included. */
public record FelledTreeResponse(
        Long id,
        Long workOrderId,
        Long treeId,
        Long speciesId,
        LocalDate felledOn,
        BigDecimal stumpDiamCm,
        BigDecimal totalVolumeM3,
        BigDecimal latitude,
        BigDecimal longitude,
        UUID clientUuid,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
