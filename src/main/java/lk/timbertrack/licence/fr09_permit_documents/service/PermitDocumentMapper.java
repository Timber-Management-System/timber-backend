package lk.timbertrack.licence.fr09_permit_documents.service;

import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentResponse;
import lk.timbertrack.licence.fr09_permit_documents.domain.PermitDocument;

/** Plain Java mapping between PermitDocument and its DTOs. Add a field here when you add a column. */
public final class PermitDocumentMapper {

    private PermitDocumentMapper() {
    }

    public static PermitDocumentResponse toResponse(PermitDocument e) {
        return new PermitDocumentResponse(
                e.getId(),
                e.getPermitKind(),
                e.getPermitId(),
                e.getFileId(),
                e.getDocType(),
                e.getDocNo(),
                e.getExpiresOn(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PermitDocumentRequest r, PermitDocument e) {
        if (r.permitKind() != null) {
            e.setPermitKind(r.permitKind());
        }
        if (r.permitId() != null) {
            e.setPermitId(r.permitId());
        }
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.docType() != null) {
            e.setDocType(r.docType());
        }
        if (r.docNo() != null) {
            e.setDocNo(r.docNo());
        }
        if (r.expiresOn() != null) {
            e.setExpiresOn(r.expiresOn());
        }
    }
}
