package lk.timbertrack.sawmill.fr28_quality_grading.domain;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table sawmill.quality_inspections (FR-28 Quality grading).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "quality_inspections", schema = "sawmill")
public class QualityInspection extends BaseEntity {

    @Column(name = "inspection_no", nullable = false)
    private String inspectionNo;

    @Column(name = "output_id")
    private Long outputId; // FK -> sawmill.production_outputs

    @Column(name = "inspected_at")
    private Instant inspectedAt;

    @Column(name = "inspector_id")
    private Long inspectorId;

    @Column(name = "result")
    private String result;

    @Column(name = "moisture_pct", precision = 5, scale = 2)
    private BigDecimal moisturePct;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "defects")
    private JsonNode defects;

    @Column(name = "grade_assigned")
    private String gradeAssigned;

    public String getInspectionNo() {
        return inspectionNo;
    }

    public void setInspectionNo(String inspectionNo) {
        this.inspectionNo = inspectionNo;
    }

    public Long getOutputId() {
        return outputId;
    }

    public void setOutputId(Long outputId) {
        this.outputId = outputId;
    }

    public Instant getInspectedAt() {
        return inspectedAt;
    }

    public void setInspectedAt(Instant inspectedAt) {
        this.inspectedAt = inspectedAt;
    }

    public Long getInspectorId() {
        return inspectorId;
    }

    public void setInspectorId(Long inspectorId) {
        this.inspectorId = inspectorId;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public BigDecimal getMoisturePct() {
        return moisturePct;
    }

    public void setMoisturePct(BigDecimal moisturePct) {
        this.moisturePct = moisturePct;
    }

    public JsonNode getDefects() {
        return defects;
    }

    public void setDefects(JsonNode defects) {
        this.defects = defects;
    }

    public String getGradeAssigned() {
        return gradeAssigned;
    }

    public void setGradeAssigned(String gradeAssigned) {
        this.gradeAssigned = gradeAssigned;
    }
}
