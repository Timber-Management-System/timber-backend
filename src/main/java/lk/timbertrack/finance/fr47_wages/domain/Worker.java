package lk.timbertrack.finance.fr47_wages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table finance.workers (FR-47 Wages).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "workers", schema = "finance")
public class Worker extends BaseEntity implements HasStatus {

    @Column(name = "worker_code", nullable = false)
    private String workerCode;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "team_id")
    private Long teamId; // FK -> felling.teams

    @Column(name = "role")
    private String role;

    @Column(name = "crew")
    private String crew;

    @Column(name = "site")
    private String site;

    @Column(name = "daily_rate", precision = 14, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "overtime_rate", precision = 14, scale = 2)
    private BigDecimal overtimeRate;

    @Column(name = "bank_name")
    private String bankName;

    @Column(name = "bank_account_enc")
    private byte[] bankAccountEnc;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    public String getWorkerCode() {
        return workerCode;
    }

    public void setWorkerCode(String workerCode) {
        this.workerCode = workerCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }

    public BigDecimal getOvertimeRate() {
        return overtimeRate;
    }

    public void setOvertimeRate(BigDecimal overtimeRate) {
        this.overtimeRate = overtimeRate;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public byte[] getBankAccountEnc() {
        return bankAccountEnc;
    }

    public void setBankAccountEnc(byte[] bankAccountEnc) {
        this.bankAccountEnc = bankAccountEnc;
    }

    public String getCrew() {
        return crew;
    }

    public void setCrew(String crew) {
        this.crew = crew;
    }

    public String getSite() {
        return site;
    }

    public void setSite(String site) {
        this.site = site;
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
