package lk.timbertrack.felling.fr17_log_tags.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table felling.logs (FR-17 Log tags).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "logs", schema = "felling")
public class TimberLog extends BaseEntity implements HasStatus {

    @Column(name = "log_no", nullable = false)
    private String logNo;

    @Column(name = "felled_tree_id", nullable = false)
    private Long felledTreeId; // FK -> felling.felled_trees

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "length_m", precision = 5, scale = 2)
    private BigDecimal lengthM;

    @Column(name = "small_end_cm", precision = 6, scale = 1)
    private BigDecimal smallEndCm;

    @Column(name = "large_end_cm", precision = 6, scale = 1)
    private BigDecimal largeEndCm;

    @Column(name = "mid_girth_cm", precision = 6, scale = 1)
    private BigDecimal midGirthCm;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "grade")
    private String grade;

    @Column(name = "qr_code")
    private String qrCode;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    public String getLogNo() {
        return logNo;
    }

    public void setLogNo(String logNo) {
        this.logNo = logNo;
    }

    public Long getFelledTreeId() {
        return felledTreeId;
    }

    public void setFelledTreeId(Long felledTreeId) {
        this.felledTreeId = felledTreeId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public BigDecimal getLengthM() {
        return lengthM;
    }

    public void setLengthM(BigDecimal lengthM) {
        this.lengthM = lengthM;
    }

    public BigDecimal getSmallEndCm() {
        return smallEndCm;
    }

    public void setSmallEndCm(BigDecimal smallEndCm) {
        this.smallEndCm = smallEndCm;
    }

    public BigDecimal getLargeEndCm() {
        return largeEndCm;
    }

    public void setLargeEndCm(BigDecimal largeEndCm) {
        this.largeEndCm = largeEndCm;
    }

    public BigDecimal getMidGirthCm() {
        return midGirthCm;
    }

    public void setMidGirthCm(BigDecimal midGirthCm) {
        this.midGirthCm = midGirthCm;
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

    public String getQrCode() {
        return qrCode;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }
}
