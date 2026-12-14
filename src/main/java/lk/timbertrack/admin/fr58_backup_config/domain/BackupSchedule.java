package lk.timbertrack.admin.fr58_backup_config.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table admin.backup_schedule (FR-58 Backup and system configuration).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "backup_schedule", schema = "admin")
public class BackupSchedule extends BaseEntity {

    @Column(name = "cron")
    private String cron;

    @Column(name = "keep_daily")
    private Integer keepDaily;

    @Column(name = "keep_weekly")
    private Integer keepWeekly;

    @Column(name = "keep_monthly")
    private Integer keepMonthly;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }

    public Integer getKeepDaily() {
        return keepDaily;
    }

    public void setKeepDaily(Integer keepDaily) {
        this.keepDaily = keepDaily;
    }

    public Integer getKeepWeekly() {
        return keepWeekly;
    }

    public void setKeepWeekly(Integer keepWeekly) {
        this.keepWeekly = keepWeekly;
    }

    public Integer getKeepMonthly() {
        return keepMonthly;
    }

    public void setKeepMonthly(Integer keepMonthly) {
        this.keepMonthly = keepMonthly;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
