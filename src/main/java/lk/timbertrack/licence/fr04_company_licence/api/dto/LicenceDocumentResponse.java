package lk.timbertrack.licence.fr04_company_licence.api.dto;

import java.time.Instant;

/** What the API returns for one licence.licence_documents row. Secret columns are never included. */
public record LicenceDocumentResponse(
        Long id,
        Long licenceId,
        Long fileId,
        String docType,
        Instant uploadedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
