package lk.timbertrack.sawmill.fr28_quality_grading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.inspection_evidence (FR-28 Quality grading).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "inspection_evidence", schema = "sawmill")
public class InspectionEvidence extends BaseEntity {

    @Column(name = "inspection_id", nullable = false)
    private Long inspectionId; // FK -> sawmill.quality_inspections

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "caption")
    private String caption;

    public Long getInspectionId() {
        return inspectionId;
    }

    public void setInspectionId(Long inspectionId) {
        this.inspectionId = inspectionId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }
}
