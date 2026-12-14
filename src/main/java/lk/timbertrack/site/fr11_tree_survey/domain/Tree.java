package lk.timbertrack.site.fr11_tree_survey.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table site.trees (FR-11 Tree survey).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "trees", schema = "site")
public class Tree extends BaseEntity implements HasStatus {

    @Column(name = "tag_no", nullable = false)
    private String tagNo;

    @Column(name = "lot_id", nullable = false)
    private Long lotId; // FK -> site.lots

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "girth_cm", precision = 6, scale = 1)
    private BigDecimal girthCm;

    @Column(name = "height_m", precision = 5, scale = 1)
    private BigDecimal heightM;

    @Column(name = "est_volume_m3", precision = 12, scale = 3)
    private BigDecimal estVolumeM3;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "condition")
    private String condition;

    @Column(name = "is_protected", nullable = false)
    private Boolean isProtected = Boolean.FALSE;

    @Column(name = "status", nullable = false)
    private String status = "PENDING_APPROVAL";

    @Column(name = "surveyed_on")
    private LocalDate surveyedOn;

    @Column(name = "surveyed_by")
    private Long surveyedBy;

    public String getTagNo() {
        return tagNo;
    }

    public void setTagNo(String tagNo) {
        this.tagNo = tagNo;
    }

    public Long getLotId() {
        return lotId;
    }

    public void setLotId(Long lotId) {
        this.lotId = lotId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public BigDecimal getGirthCm() {
        return girthCm;
    }

    public void setGirthCm(BigDecimal girthCm) {
        this.girthCm = girthCm;
    }

    public BigDecimal getHeightM() {
        return heightM;
    }

    public void setHeightM(BigDecimal heightM) {
        this.heightM = heightM;
    }

    public BigDecimal getEstVolumeM3() {
        return estVolumeM3;
    }

    public void setEstVolumeM3(BigDecimal estVolumeM3) {
        this.estVolumeM3 = estVolumeM3;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public Boolean getIsProtected() {
        return isProtected;
    }

    public void setIsProtected(Boolean isProtected) {
        this.isProtected = isProtected;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getSurveyedOn() {
        return surveyedOn;
    }

    public void setSurveyedOn(LocalDate surveyedOn) {
        this.surveyedOn = surveyedOn;
    }

    public Long getSurveyedBy() {
        return surveyedBy;
    }

    public void setSurveyedBy(Long surveyedBy) {
        this.surveyedBy = surveyedBy;
    }
}
