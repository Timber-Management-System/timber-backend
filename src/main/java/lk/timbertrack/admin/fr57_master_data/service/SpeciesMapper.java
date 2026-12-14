package lk.timbertrack.admin.fr57_master_data.service;

import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesResponse;
import lk.timbertrack.admin.fr57_master_data.domain.Species;

/** Plain Java mapping between Species and its DTOs. Add a field here when you add a column. */
public final class SpeciesMapper {

    private SpeciesMapper() {
    }

    public static SpeciesResponse toResponse(Species e) {
        return new SpeciesResponse(
                e.getId(),
                e.getCode(),
                e.getCommonName(),
                e.getScientificName(),
                e.getLocalName(),
                e.getDensityKgM3(),
                e.getGradeRules(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SpeciesRequest r, Species e) {
        if (r.code() != null) {
            e.setCode(r.code());
        }
        if (r.commonName() != null) {
            e.setCommonName(r.commonName());
        }
        if (r.scientificName() != null) {
            e.setScientificName(r.scientificName());
        }
        if (r.localName() != null) {
            e.setLocalName(r.localName());
        }
        if (r.densityKgM3() != null) {
            e.setDensityKgM3(r.densityKgM3());
        }
        if (r.gradeRules() != null) {
            e.setGradeRules(r.gradeRules());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
