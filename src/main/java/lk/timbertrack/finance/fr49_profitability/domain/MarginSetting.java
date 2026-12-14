package lk.timbertrack.finance.fr49_profitability.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table finance.margin_settings (FR-49 Profitability).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "margin_settings", schema = "finance")
public class MarginSetting extends BaseEntity {

    @Column(name = "target_margin_pct", precision = 5, scale = 2)
    private BigDecimal targetMarginPct;

    @Column(name = "warning_margin_pct", precision = 5, scale = 2)
    private BigDecimal warningMarginPct;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    public BigDecimal getTargetMarginPct() {
        return targetMarginPct;
    }

    public void setTargetMarginPct(BigDecimal targetMarginPct) {
        this.targetMarginPct = targetMarginPct;
    }

    public BigDecimal getWarningMarginPct() {
        return warningMarginPct;
    }

    public void setWarningMarginPct(BigDecimal warningMarginPct) {
        this.warningMarginPct = warningMarginPct;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }
}
