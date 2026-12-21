package lk.timbertrack.licence.fr09_permit_documents.domain;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table licence.permit_documents (FR-09 Permit documents).
 * Columns match the Flyway migrations (0903, 1000, 1600) in src/main/resources/db/migration.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "permit_documents", schema = "licence")
public class PermitDocument extends BaseEntity implements HasStatus {

    @Column(name = "permit_kind")
    private String permitKind;

    @Column(name = "permit_id")
    private Long permitId;

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    @Column(name = "doc_type")
    private String docType;

    @Column(name = "doc_no")
    private String docNo;

    @Column(name = "title")
    private String title;

    @Column(name = "category")
    private String category;

    @Column(name = "format")
    private String format;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "linked_reference")
    private String linkedReference;

    @Column(name = "linked_note")
    private String linkedNote;

    @Column(name = "status", nullable = false)
    private String status = "PENDING_REVIEW";

    @Column(name = "note")
    private String note;

    @Column(name = "decision_reason")
    private String decisionReason;

    @Column(name = "uploaded_by")
    private Long uploadedBy; // FK -> auth.users

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();

    @Column(name = "verified_by")
    private Long verifiedBy; // FK -> auth.users

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "retain_until")
    private LocalDate retainUntil;

    @Column(name = "doc_revision", nullable = false)
    private Integer docRevision = 1;

    @Column(name = "replaces_id")
    private Long replacesId; // FK -> licence.permit_documents

    @Column(name = "superseded_by_id")
    private Long supersededById; // FK -> licence.permit_documents

    @Column(name = "legal_hold", nullable = false)
    private Boolean legalHold = false;

    @Column(name = "legal_hold_reason")
    private String legalHoldReason;

    @Column(name = "legal_hold_by")
    private Long legalHoldBy; // FK -> auth.users

    @Column(name = "legal_hold_at")
    private Instant legalHoldAt;

    @Column(name = "period_from")
    private LocalDate periodFrom;

    @Column(name = "period_to")
    private LocalDate periodTo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "included_ids", columnDefinition = "jsonb")
    private JsonNode includedIds;

    @Column(name = "linked_count")
    private Integer linkedCount;

    public String getPermitKind() {
        return permitKind;
    }

    public void setPermitKind(String permitKind) {
        this.permitKind = permitKind;
    }

    public Long getPermitId() {
        return permitId;
    }

    public void setPermitId(Long permitId) {
        this.permitId = permitId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getDocType() {
        return docType;
    }

    public void setDocType(String docType) {
        this.docType = docType;
    }

    public String getDocNo() {
        return docNo;
    }

    public void setDocNo(String docNo) {
        this.docNo = docNo;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getLinkedReference() {
        return linkedReference;
    }

    public void setLinkedReference(String linkedReference) {
        this.linkedReference = linkedReference;
    }

    public String getLinkedNote() {
        return linkedNote;
    }

    public void setLinkedNote(String linkedNote) {
        this.linkedNote = linkedNote;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void setDecisionReason(String decisionReason) {
        this.decisionReason = decisionReason;
    }

    public Long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(Long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Long getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Long verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public LocalDate getRetainUntil() {
        return retainUntil;
    }

    public void setRetainUntil(LocalDate retainUntil) {
        this.retainUntil = retainUntil;
    }

    public Integer getDocRevision() {
        return docRevision;
    }

    public void setDocRevision(Integer docRevision) {
        this.docRevision = docRevision;
    }

    public Long getReplacesId() {
        return replacesId;
    }

    public void setReplacesId(Long replacesId) {
        this.replacesId = replacesId;
    }

    public Long getSupersededById() {
        return supersededById;
    }

    public void setSupersededById(Long supersededById) {
        this.supersededById = supersededById;
    }

    public Boolean getLegalHold() {
        return legalHold;
    }

    public void setLegalHold(Boolean legalHold) {
        this.legalHold = legalHold;
    }

    public String getLegalHoldReason() {
        return legalHoldReason;
    }

    public void setLegalHoldReason(String legalHoldReason) {
        this.legalHoldReason = legalHoldReason;
    }

    public Long getLegalHoldBy() {
        return legalHoldBy;
    }

    public void setLegalHoldBy(Long legalHoldBy) {
        this.legalHoldBy = legalHoldBy;
    }

    public Instant getLegalHoldAt() {
        return legalHoldAt;
    }

    public void setLegalHoldAt(Instant legalHoldAt) {
        this.legalHoldAt = legalHoldAt;
    }

    public LocalDate getPeriodFrom() {
        return periodFrom;
    }

    public void setPeriodFrom(LocalDate periodFrom) {
        this.periodFrom = periodFrom;
    }

    public LocalDate getPeriodTo() {
        return periodTo;
    }

    public void setPeriodTo(LocalDate periodTo) {
        this.periodTo = periodTo;
    }

    public JsonNode getIncludedIds() {
        return includedIds;
    }

    public void setIncludedIds(JsonNode includedIds) {
        this.includedIds = includedIds;
    }

    public Integer getLinkedCount() {
        return linkedCount;
    }

    public void setLinkedCount(Integer linkedCount) {
        this.linkedCount = linkedCount;
    }
}
