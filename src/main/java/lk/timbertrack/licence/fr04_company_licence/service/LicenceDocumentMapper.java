package lk.timbertrack.licence.fr04_company_licence.service;

import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentResponse;
import lk.timbertrack.licence.fr04_company_licence.domain.LicenceDocument;

/** Plain Java mapping between LicenceDocument and its DTOs. Add a field here when you add a column. */
public final class LicenceDocumentMapper {

    private LicenceDocumentMapper() {
    }

    public static LicenceDocumentResponse toResponse(LicenceDocument e) {
        return new LicenceDocumentResponse(
                e.getId(),
                e.getLicenceId(),
                e.getFileId(),
                e.getDocType(),
                e.getUploadedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LicenceDocumentRequest r, LicenceDocument e) {
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.docType() != null) {
            e.setDocType(r.docType());
        }
    }
}
