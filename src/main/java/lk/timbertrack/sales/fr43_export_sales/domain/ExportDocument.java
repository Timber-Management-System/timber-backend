package lk.timbertrack.sales.fr43_export_sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sales.export_documents (FR-43 Export sales).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "export_documents", schema = "sales")
public class ExportDocument extends BaseEntity {

    @Column(name = "export_sale_id", nullable = false)
    private Long exportSaleId; // FK -> sales.export_sales

    @Column(name = "doc_type")
    private String docType;

    @Column(name = "doc_no")
    private String docNo;

    @Column(name = "issuer")
    private String issuer;

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "required", nullable = false)
    private Boolean required = Boolean.TRUE;

    @Column(name = "verification")
    private String verification;

    @Column(name = "defect_note")
    private String defectNote;

    @Column(name = "verified_by")
    private Long verifiedBy;

    public Long getExportSaleId() {
        return exportSaleId;
    }

    public void setExportSaleId(Long exportSaleId) {
        this.exportSaleId = exportSaleId;
    }

    public String getDocType() {
        return docType;
    }

    public void setDocType(String docType) {
        this.docType = docType;
    }

    public String getDocNo() {
        return docNo;
    }

    public void setDocNo(String docNo) {
        this.docNo = docNo;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public String getVerification() {
        return verification;
    }

    public void setVerification(String verification) {
        this.verification = verification;
    }

    public String getDefectNote() {
        return defectNote;
    }

    public void setDefectNote(String defectNote) {
        this.defectNote = defectNote;
    }

    public Long getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Long verifiedBy) {
        this.verifiedBy = verifiedBy;
    }
}
