package lk.timbertrack.site.fr13_protected_species.api.dto;

import java.time.Instant;

/** What the API returns for one site.protected_species_events row. Secret columns are never included. */
public record ProtectedSpeciesEventResponse(
        Long id,
        Long treeId,
        Long protectedSpeciesId,
        String event,
        String approvalRef,
        Long byUser,
        Instant at,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
