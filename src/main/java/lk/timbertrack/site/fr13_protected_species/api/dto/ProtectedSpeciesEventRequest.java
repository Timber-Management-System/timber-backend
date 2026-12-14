package lk.timbertrack.site.fr13_protected_species.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one site.protected_species_events row under its parent. The parent id comes from the URL.
 */
public record ProtectedSpeciesEventRequest(
        Long treeId,
        @Size(max = 64) String event,
        @Size(max = 255) String approvalRef) {
}
