package lk.timbertrack.sales.fr43_export_sales.service;

import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentResponse;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportDocument;

/** Plain Java mapping between ExportDocument and its DTOs. Add a field here when you add a column. */
public final class ExportDocumentMapper {

    private ExportDocumentMapper() {
    }

    public static ExportDocumentResponse toResponse(ExportDocument e) {
        return new ExportDocumentResponse(
                e.getId(),
                e.getExportSaleId(),
                e.getDocType(),
                e.getDocNo(),
                e.getIssuer(),
                e.getFileId(),
                e.getRequired(),
                e.getVerification(),
                e.getDefectNote(),
                e.getVerifiedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ExportDocumentRequest r, ExportDocument e) {
        if (r.docType() != null) {
            e.setDocType(r.docType());
        }
        if (r.docNo() != null) {
            e.setDocNo(r.docNo());
        }
        if (r.issuer() != null) {
            e.setIssuer(r.issuer());
        }
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.required() != null) {
            e.setRequired(r.required());
        }
        if (r.verification() != null) {
            e.setVerification(r.verification());
        }
        if (r.defectNote() != null) {
            e.setDefectNote(r.defectNote());
        }
        if (r.verifiedBy() != null) {
            e.setVerifiedBy(r.verifiedBy());
        }
    }
}
