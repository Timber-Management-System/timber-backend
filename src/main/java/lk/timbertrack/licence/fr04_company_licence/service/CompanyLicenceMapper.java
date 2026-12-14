package lk.timbertrack.licence.fr04_company_licence.service;

import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceResponse;
import lk.timbertrack.licence.fr04_company_licence.domain.CompanyLicence;

/** Plain Java mapping between CompanyLicence and its DTOs. Add a field here when you add a column. */
public final class CompanyLicenceMapper {

    private CompanyLicenceMapper() {
    }

    public static CompanyLicenceResponse toResponse(CompanyLicence e) {
        return new CompanyLicenceResponse(
                e.getId(),
                e.getLicenceNo(),
                e.getLicenceType(),
                e.getIssuingAuthority(),
                e.getHolderName(),
                e.getIssuedOn(),
                e.getExpiresOn(),
                e.getStatus(),
                e.getNotes(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CompanyLicenceRequest r, CompanyLicence e) {
        if (r.licenceNo() != null) {
            e.setLicenceNo(r.licenceNo());
        }
        if (r.licenceType() != null) {
            e.setLicenceType(r.licenceType());
        }
        if (r.issuingAuthority() != null) {
            e.setIssuingAuthority(r.issuingAuthority());
        }
        if (r.holderName() != null) {
            e.setHolderName(r.holderName());
        }
        if (r.issuedOn() != null) {
            e.setIssuedOn(r.issuedOn());
        }
        if (r.expiresOn() != null) {
            e.setExpiresOn(r.expiresOn());
        }
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
    }
}
