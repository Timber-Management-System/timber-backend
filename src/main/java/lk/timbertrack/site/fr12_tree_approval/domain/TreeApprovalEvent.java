package lk.timbertrack.site.fr12_tree_approval.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table site.tree_approval_events (FR-12 Tree approval).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "tree_approval_events", schema = "site")
public class TreeApprovalEvent extends BaseEntity {

    @Column(name = "tree_id", nullable = false)
    private Long treeId; // FK -> site.trees

    @Column(name = "action")
    private String action;

    @Column(name = "reason")
    private String reason;

    @Column(name = "by_user")
    private Long byUser;

    @Column(name = "at")
    private Instant at;

    public Long getTreeId() {
        return treeId;
    }

    public void setTreeId(Long treeId) {
        this.treeId = treeId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getByUser() {
        return byUser;
    }

    public void setByUser(Long byUser) {
        this.byUser = byUser;
    }

    public Instant getAt() {
        return at;
    }

    public void setAt(Instant at) {
        this.at = at;
    }
}
