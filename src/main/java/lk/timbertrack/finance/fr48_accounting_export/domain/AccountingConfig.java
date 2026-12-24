package lk.timbertrack.finance.fr48_accounting_export.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table finance.accounting_config (FR-48 Accounting export).
 * Columns match the Flyway migrations in src/main/resources/db/migration. Change both together.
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

    @Column(name = "accounting_system", nullable = false)
    private String accountingSystem = "CSV_FILE";

    @Column(name = "export_mode", nullable = false)
    private String exportMode = "FILE_EXPORT";

    @Column(name = "scopes", nullable = false)
    private String scopes = "[\"invoices\",\"payments\",\"supplierBills\",\"costJournals\"]";

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    @Column(name = "schedule", nullable = false)
    private String schedule = "MANUAL";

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

    public String getAccountingSystem() {
        return accountingSystem;
    }

    public void setAccountingSystem(String accountingSystem) {
        this.accountingSystem = accountingSystem;
    }

    public String getExportMode() {
        return exportMode;
    }

    public void setExportMode(String exportMode) {
        this.exportMode = exportMode;
    }

    public String getScopes() {
        return scopes;
    }

    public void setScopes(String scopes) {
        this.scopes = scopes;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }
}
