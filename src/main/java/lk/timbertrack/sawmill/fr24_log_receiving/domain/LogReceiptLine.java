package lk.timbertrack.sawmill.fr24_log_receiving.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.log_receipt_lines (FR-24 Log receiving).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "log_receipt_lines", schema = "sawmill")
public class LogReceiptLine extends BaseEntity {

    @Column(name = "receipt_id", nullable = false)
    private Long receiptId; // FK -> sawmill.log_receipts

    @Column(name = "log_id")
    private Long logId;

    @Column(name = "length_m", precision = 5, scale = 2)
    private BigDecimal lengthM;

    @Column(name = "girth_cm", precision = 6, scale = 1)
    private BigDecimal girthCm;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "grade")
    private String grade;

    @Column(name = "condition")
    private String condition;

    @Column(name = "voided", nullable = false)
    private boolean voided;

    @Column(name = "void_reason")
    private String voidReason;

    public boolean isVoided() {
        return voided;
    }

    public void setVoided(boolean voided) {
        this.voided = voided;
    }

    public String getVoidReason() {
        return voidReason;
    }

    public void setVoidReason(String voidReason) {
        this.voidReason = voidReason;
    }

    public Long getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(Long receiptId) {
        this.receiptId = receiptId;
    }

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public BigDecimal getLengthM() {
        return lengthM;
    }

    public void setLengthM(BigDecimal lengthM) {
        this.lengthM = lengthM;
    }

    public BigDecimal getGirthCm() {
        return girthCm;
    }

    public void setGirthCm(BigDecimal girthCm) {
        this.girthCm = girthCm;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }
}
