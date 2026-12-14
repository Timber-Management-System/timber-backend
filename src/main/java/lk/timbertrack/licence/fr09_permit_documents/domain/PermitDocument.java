package lk.timbertrack.licence.fr09_permit_documents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.permit_documents (FR-09 Permit documents).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "permit_documents", schema = "licence")
public class PermitDocument extends BaseEntity {

    @Column(name = "permit_kind")
    private String permitKind;

    @Column(name = "permit_id")
    private Long permitId;

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "doc_type")
    private String docType;

    @Column(name = "doc_no")
    private String docNo;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    public String getPermitKind() {
        return permitKind;
    }

    public void setPermitKind(String permitKind) {
        this.permitKind = permitKind;
    }

    public Long getPermitId() {
        return permitId;
    }

    public void setPermitId(Long permitId) {
        this.permitId = permitId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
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

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }
}
