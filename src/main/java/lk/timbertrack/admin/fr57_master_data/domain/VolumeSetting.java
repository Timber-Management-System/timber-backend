package lk.timbertrack.admin.fr57_master_data.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table admin.volume_settings (FR-57 Master data).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "volume_settings", schema = "admin")
public class VolumeSetting extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "formula")
    private String formula;

    @Column(name = "bark_allowance_pct", precision = 5, scale = 2)
    private BigDecimal barkAllowancePct;

    @Column(name = "rounding_scale")
    private Short roundingScale;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private Long approvedBy;

    public String getFormula() {
        return formula;
    }

    public void setFormula(String formula) {
        this.formula = formula;
    }

    public BigDecimal getBarkAllowancePct() {
        return barkAllowancePct;
    }

    public void setBarkAllowancePct(BigDecimal barkAllowancePct) {
        this.barkAllowancePct = barkAllowancePct;
    }

    public Short getRoundingScale() {
        return roundingScale;
    }

    public void setRoundingScale(Short roundingScale) {
        this.roundingScale = roundingScale;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public Long getApprovedBy() {
        return approvedBy;
    }

    @Override
    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }
}
