package lk.timbertrack.finance.fr48_accounting_export.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table finance.accounting_config (FR-48 Accounting export).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "accounting_config", schema = "finance")
public class AccountingConfig extends BaseEntity {

    @Column(name = "target_format")
    private String targetFormat;

    @Column(name = "period_close_day")
    private Integer periodCloseDay;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public String getTargetFormat() {
        return targetFormat;
    }

    public void setTargetFormat(String targetFormat) {
        this.targetFormat = targetFormat;
    }

    public Integer getPeriodCloseDay() {
        return periodCloseDay;
    }

    public void setPeriodCloseDay(Integer periodCloseDay) {
        this.periodCloseDay = periodCloseDay;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
