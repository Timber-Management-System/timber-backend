package lk.timbertrack.site.fr13_protected_species.service;

import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesResponse;
import lk.timbertrack.site.fr13_protected_species.domain.ProtectedSpecies;

/** Plain Java mapping between ProtectedSpecies and its DTOs. Add a field here when you add a column. */
public final class ProtectedSpeciesMapper {

    private ProtectedSpeciesMapper() {
    }

    public static ProtectedSpeciesResponse toResponse(ProtectedSpecies e) {
        return new ProtectedSpeciesResponse(
                e.getId(),
                e.getSpeciesId(),
                e.getLegalRef(),
                e.getCategory(),
                e.getRule(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProtectedSpeciesRequest r, ProtectedSpecies e) {
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.legalRef() != null) {
            e.setLegalRef(r.legalRef());
        }
        if (r.category() != null) {
            e.setCategory(r.category());
        }
        if (r.rule() != null) {
            e.setRule(r.rule());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
