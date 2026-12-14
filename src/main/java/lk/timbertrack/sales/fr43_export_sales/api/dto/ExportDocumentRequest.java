package lk.timbertrack.sales.fr43_export_sales.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.export_documents row under its parent. The parent id comes from the URL.
 */
public record ExportDocumentRequest(
        @Size(max = 64) String docType,
        @Size(max = 64) String docNo,
        @Size(max = 255) String issuer,
        Long fileId,
        Boolean required,
        @Size(max = 255) String verification,
        @Size(max = 4000) String defectNote,
        Long verifiedBy) {
}
