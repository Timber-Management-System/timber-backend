package lk.timbertrack.sales.fr41_returns_complaints.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sales.case_messages (FR-41 Returns and complaints).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "case_messages", schema = "sales")
public class CaseMessage extends BaseEntity {

    @Column(name = "case_id", nullable = false)
    private Long caseId; // FK -> sales.cases

    @Column(name = "author_id")
    private Long authorId;

    @Column(name = "internal", nullable = false)
    private Boolean internal = Boolean.FALSE;

    @Column(name = "body")
    private String body;

    @Column(name = "sent_at")
    private Instant sentAt;

    public Long getCaseId() {
        return caseId;
    }

    public void setCaseId(Long caseId) {
        this.caseId = caseId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public Boolean getInternal() {
        return internal;
    }

    public void setInternal(Boolean internal) {
        this.internal = internal;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void setSentAt(Instant sentAt) {
        this.sentAt = sentAt;
    }
}
