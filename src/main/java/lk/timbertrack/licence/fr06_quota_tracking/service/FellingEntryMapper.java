package lk.timbertrack.licence.fr06_quota_tracking.service;

import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryRequest;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryResponse;
import lk.timbertrack.licence.fr06_quota_tracking.domain.FellingEntry;

/** Plain Java mapping between FellingEntry and its DTOs. Add a field here when you add a column. */
public final class FellingEntryMapper {

    private FellingEntryMapper() {
    }

    public static FellingEntryResponse toResponse(FellingEntry e) {
        return new FellingEntryResponse(
                e.getId(),
                e.getPermitId(),
                e.getSpeciesId(),
                e.getFelledTreeId(),
                e.getVolumeM3(),
                e.getFelledOn(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(FellingEntryRequest r, FellingEntry e) {
        if (r.permitId() != null) {
            e.setPermitId(r.permitId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.felledTreeId() != null) {
            e.setFelledTreeId(r.felledTreeId());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
        if (r.felledOn() != null) {
            e.setFelledOn(r.felledOn());
        }
    }
}
