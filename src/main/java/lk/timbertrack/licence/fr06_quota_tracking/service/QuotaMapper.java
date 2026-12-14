package lk.timbertrack.licence.fr06_quota_tracking.service;

import lk.timbertrack.licence.fr05_felling_permit.domain.PermitSpeciesQuota;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaRequest;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaResponse;

/** Plain Java mapping between PermitSpeciesQuota and its DTOs. Add a field here when you add a column. */
public final class QuotaMapper {

    private QuotaMapper() {
    }

    public static QuotaResponse toResponse(PermitSpeciesQuota e) {
        return new QuotaResponse(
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
    public static void apply(QuotaRequest r, PermitSpeciesQuota e) {
        if (r.permitId() != null) {
            e.setPermitId(r.permitId());
        }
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
