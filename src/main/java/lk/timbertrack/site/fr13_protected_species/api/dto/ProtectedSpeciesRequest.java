package lk.timbertrack.site.fr13_protected_species.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of site.protected_species.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record ProtectedSpeciesRequest(
        Long speciesId,
        @Size(max = 255) String legalRef,
        @Size(max = 64) String category,
        @Size(max = 4000) String rule,
        Boolean active,
        @NotNull(groups = OnUpdate.class) Long version) {
}
