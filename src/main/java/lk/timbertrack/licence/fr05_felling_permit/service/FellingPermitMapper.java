package lk.timbertrack.licence.fr05_felling_permit.service;

import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitResponse;
import lk.timbertrack.licence.fr05_felling_permit.domain.FellingPermit;

/** Plain Java mapping between FellingPermit and its DTOs. Add a field here when you add a column. */
public final class FellingPermitMapper {

    private FellingPermitMapper() {
    }

    public static FellingPermitResponse toResponse(FellingPermit e) {
        return new FellingPermitResponse(
                e.getId(),
                e.getPermitNo(),
                e.getLicenceId(),
                e.getSiteId(),
                e.getIssuingOfficer(),
                e.getIssuedOn(),
                e.getExpiresOn(),
                e.getStatus(),
                e.getTotalQuotaM3(),
                e.getApprovedBy(),
                e.getApprovedAt(),
                e.getSuspendReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(FellingPermitRequest r, FellingPermit e) {
        if (r.permitNo() != null) {
            e.setPermitNo(r.permitNo());
        }
        if (r.licenceId() != null) {
            e.setLicenceId(r.licenceId());
        }
        if (r.siteId() != null) {
            e.setSiteId(r.siteId());
        }
        if (r.issuingOfficer() != null) {
            e.setIssuingOfficer(r.issuingOfficer());
        }
        if (r.issuedOn() != null) {
            e.setIssuedOn(r.issuedOn());
        }
        if (r.expiresOn() != null) {
            e.setExpiresOn(r.expiresOn());
        }
        if (r.totalQuotaM3() != null) {
            e.setTotalQuotaM3(r.totalQuotaM3());
        }
        if (r.suspendReason() != null) {
            e.setSuspendReason(r.suspendReason());
        }
    }
}
