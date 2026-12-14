package lk.timbertrack.licence.fr05_felling_permit.service;

import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaResponse;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitSpeciesQuota;

/** Plain Java mapping between PermitSpeciesQuota and its DTOs. Add a field here when you add a column. */
public final class PermitSpeciesQuotaMapper {

    private PermitSpeciesQuotaMapper() {
    }

    public static PermitSpeciesQuotaResponse toResponse(PermitSpeciesQuota e) {
        return new PermitSpeciesQuotaResponse(
                e.getId(),
                e.getPermitId(),
                e.getSpeciesId(),
                e.getQuotaTrees(),
                e.getQuotaM3(),
                e.getUsedTrees(),
                e.getUsedM3(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PermitSpeciesQuotaRequest r, PermitSpeciesQuota e) {
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.quotaTrees() != null) {
            e.setQuotaTrees(r.quotaTrees());
        }
        if (r.quotaM3() != null) {
            e.setQuotaM3(r.quotaM3());
        }
    }
}
