package lk.timbertrack.finance.fr48_accounting_export.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table finance.export_runs (FR-48 Accounting export).
 * Columns match the Flyway migrations in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "export_runs", schema = "finance")
public class ExportRun extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "config_id")
    private Long configId; // FK -> finance.accounting_config

    @Column(name = "reference")
    private String reference;

    @Column(name = "accounting_system")
    private String accountingSystem;

    @Column(name = "export_mode")
    private String exportMode;

    @Column(name = "scopes")
    private String scopes;

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "row_count")
    private Integer rowCount;

    @Column(name = "status", nullable = false)
    private String status = "PENDING_APPROVAL";

    @Column(name = "approval_status", nullable = false)
    private String approvalStatus = "PENDING";

    @Column(name = "rerun_of")
    private Long rerunOf; // FK -> finance.export_runs

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "reconciled_by")
    private Long reconciledBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "approval_note")
    private String approvalNote;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "request_fingerprint")
    private String requestFingerprint;

    @Column(name = "overlap_flag", nullable = false)
    private Boolean overlapFlag = Boolean.FALSE;

    @Column(name = "overlap_refs")
    private String overlapRefs;

    @Column(name = "overlap_reason")
    private String overlapReason;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "mapping_snapshot")
    private String mappingSnapshot;

    @Column(name = "export_lines")
    private String exportLines;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "size_bytes")
    private Integer sizeBytes;

    @Column(name = "content")
    private byte[] content;

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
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

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public Long getRerunOf() {
        return rerunOf;
    }

    public void setRerunOf(Long rerunOf) {
        this.rerunOf = rerunOf;
    }

    @Override
    public Long getApprovedBy() {
        return approvedBy;
    }

    @Override
    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    @Override
    public void recordApprovedAt(Instant at) {
        this.approvedAt = at;
    }

    public Long getReconciledBy() {
        return reconciledBy;
    }

    public void setReconciledBy(Long reconciledBy) {
        this.reconciledBy = reconciledBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }

    public String getApprovalNote() {
        return approvalNote;
    }

    public void setApprovalNote(String approvalNote) {
        this.approvalNote = approvalNote;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public void setRequestFingerprint(String requestFingerprint) {
        this.requestFingerprint = requestFingerprint;
    }

    public Boolean getOverlapFlag() {
        return overlapFlag;
    }

    public void setOverlapFlag(Boolean overlapFlag) {
        this.overlapFlag = overlapFlag;
    }

    public String getOverlapRefs() {
        return overlapRefs;
    }

    public void setOverlapRefs(String overlapRefs) {
        this.overlapRefs = overlapRefs;
    }

    public String getOverlapReason() {
        return overlapReason;
    }

    public void setOverlapReason(String overlapReason) {
        this.overlapReason = overlapReason;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getMappingSnapshot() {
        return mappingSnapshot;
    }

    public void setMappingSnapshot(String mappingSnapshot) {
        this.mappingSnapshot = mappingSnapshot;
    }

    public String getExportLines() {
        return exportLines;
    }

    public void setExportLines(String exportLines) {
        this.exportLines = exportLines;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Integer getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Integer sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public byte[] getContent() {
        return content;
    }

    public void setContent(byte[] content) {
        this.content = content;
    }
}
