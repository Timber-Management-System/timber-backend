package lk.timbertrack.site.fr13_protected_species.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table site.protected_species_events (FR-13 Protected species).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "protected_species_events", schema = "site")
public class ProtectedSpeciesEvent extends BaseEntity {

    @Column(name = "tree_id")
    private Long treeId; // FK -> site.trees

    @Column(name = "protected_species_id", nullable = false)
    private Long protectedSpeciesId; // FK -> site.protected_species

    @Column(name = "event")
    private String event;

    @Column(name = "approval_ref")
    private String approvalRef;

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

    public Long getProtectedSpeciesId() {
        return protectedSpeciesId;
    }

    public void setProtectedSpeciesId(Long protectedSpeciesId) {
        this.protectedSpeciesId = protectedSpeciesId;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public String getApprovalRef() {
        return approvalRef;
    }

    public void setApprovalRef(String approvalRef) {
        this.approvalRef = approvalRef;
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
