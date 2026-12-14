package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.permit_documents row. Secret columns are never included. */
public record PermitDocumentResponse(
        Long id,
        String permitKind,
        Long permitId,
        Long fileId,
        String docType,
        String docNo,
        LocalDate expiresOn,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
