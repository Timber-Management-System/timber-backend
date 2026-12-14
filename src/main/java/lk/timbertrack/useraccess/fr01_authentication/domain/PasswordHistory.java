package lk.timbertrack.useraccess.fr01_authentication.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table auth.password_history (FR-01 Authentication and roles).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "password_history", schema = "auth")
public class PasswordHistory extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId; // FK -> auth.users

    @Column(name = "hash")
    private String hash;

    @Column(name = "changed_at")
    private Instant changedAt;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }
}
