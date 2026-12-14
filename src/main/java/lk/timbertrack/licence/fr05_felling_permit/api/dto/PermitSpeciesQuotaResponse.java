package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one licence.permit_species_quotas row. Secret columns are never included. */
public record PermitSpeciesQuotaResponse(
        Long id,
        Long permitId,
        Long speciesId,
        Integer quotaTrees,
        BigDecimal quotaM3,
        Integer usedTrees,
        BigDecimal usedM3,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
