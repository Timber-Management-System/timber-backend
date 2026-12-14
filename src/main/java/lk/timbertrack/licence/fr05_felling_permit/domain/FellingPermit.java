package lk.timbertrack.licence.fr05_felling_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table licence.felling_permits (FR-05 Felling permit).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "felling_permits", schema = "licence")
public class FellingPermit extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "permit_no", nullable = false)
    private String permitNo;

    @Column(name = "licence_id", nullable = false)
    private Long licenceId; // FK -> licence.company_licences

    @Column(name = "site_id")
    private Long siteId; // FK -> site.sites

    @Column(name = "issuing_officer")
    private String issuingOfficer;

    @Column(name = "issued_on")
    private LocalDate issuedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "total_quota_m3", precision = 12, scale = 3)
    private BigDecimal totalQuotaM3;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "suspend_reason")
    private String suspendReason;

    public String getPermitNo() {
        return permitNo;
    }

    public void setPermitNo(String permitNo) {
        this.permitNo = permitNo;
    }

    public Long getLicenceId() {
        return licenceId;
    }

    public void setLicenceId(Long licenceId) {
        this.licenceId = licenceId;
    }

    public Long getSiteId() {
        return siteId;
    }

    public void setSiteId(Long siteId) {
        this.siteId = siteId;
    }

    public String getIssuingOfficer() {
        return issuingOfficer;
    }

    public void setIssuingOfficer(String issuingOfficer) {
        this.issuingOfficer = issuingOfficer;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public void setIssuedOn(LocalDate issuedOn) {
        this.issuedOn = issuedOn;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getTotalQuotaM3() {
        return totalQuotaM3;
    }

    public void setTotalQuotaM3(BigDecimal totalQuotaM3) {
        this.totalQuotaM3 = totalQuotaM3;
    }

    @Override
    public Long getApprovedBy() {
        return approvedBy;
    }

    @Override
    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }

    public String getSuspendReason() {
        return suspendReason;
    }

    public void setSuspendReason(String suspendReason) {
        this.suspendReason = suspendReason;
    }

    @Override
    public void recordApprovedAt(Instant at) {
        this.approvedAt = at;
    }
}
