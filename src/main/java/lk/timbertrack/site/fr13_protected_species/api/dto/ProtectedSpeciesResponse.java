package lk.timbertrack.site.fr13_protected_species.api.dto;

import java.time.Instant;

/** What the API returns for one site.protected_species row. Secret columns are never included. */
public record ProtectedSpeciesResponse(
        Long id,
        Long speciesId,
        String legalRef,
        String category,
        String rule,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
