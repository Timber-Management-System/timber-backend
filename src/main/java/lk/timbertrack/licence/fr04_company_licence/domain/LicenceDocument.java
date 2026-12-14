package lk.timbertrack.licence.fr04_company_licence.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.licence_documents (FR-04 Company licence).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "licence_documents", schema = "licence")
public class LicenceDocument extends BaseEntity {

    @Column(name = "licence_id", nullable = false)
    private Long licenceId; // FK -> licence.company_licences

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "doc_type")
    private String docType;

    @Column(name = "uploaded_at")
    private Instant uploadedAt;

    public Long getLicenceId() {
        return licenceId;
    }

    public void setLicenceId(Long licenceId) {
        this.licenceId = licenceId;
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

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}
