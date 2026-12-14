package lk.timbertrack.site.fr14_replanting.service;

import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingRecordRequest;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingRecordResponse;
import lk.timbertrack.site.fr14_replanting.domain.ReplantingRecord;

/** Plain Java mapping between ReplantingRecord and its DTOs. Add a field here when you add a column. */
public final class ReplantingRecordMapper {

    private ReplantingRecordMapper() {
    }

    public static ReplantingRecordResponse toResponse(ReplantingRecord e) {
        return new ReplantingRecordResponse(
                e.getId(),
                e.getSiteId(),
                e.getLotId(),
                e.getSpeciesId(),
                e.getSeedlings(),
                e.getPlantedOn(),
                e.getSurvivalPct(),
                e.getCheckedOn(),
                e.getNotes(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ReplantingRecordRequest r, ReplantingRecord e) {
        if (r.siteId() != null) {
            e.setSiteId(r.siteId());
        }
        if (r.lotId() != null) {
            e.setLotId(r.lotId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.seedlings() != null) {
            e.setSeedlings(r.seedlings());
        }
        if (r.plantedOn() != null) {
            e.setPlantedOn(r.plantedOn());
        }
        if (r.survivalPct() != null) {
            e.setSurvivalPct(r.survivalPct());
        }
        if (r.checkedOn() != null) {
            e.setCheckedOn(r.checkedOn());
        }
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
    }
}
