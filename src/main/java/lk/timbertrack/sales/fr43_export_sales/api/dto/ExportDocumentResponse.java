package lk.timbertrack.sales.fr43_export_sales.api.dto;

import java.time.Instant;

/** What the API returns for one sales.export_documents row. Secret columns are never included. */
public record ExportDocumentResponse(
        Long id,
        Long exportSaleId,
        String docType,
        String docNo,
        String issuer,
        Long fileId,
        Boolean required,
        String verification,
        String defectNote,
        Long verifiedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
