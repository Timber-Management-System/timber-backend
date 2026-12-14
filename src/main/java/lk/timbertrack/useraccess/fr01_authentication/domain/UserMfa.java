package lk.timbertrack.useraccess.fr01_authentication.domain;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table auth.user_mfa (FR-01 Authentication and roles).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "user_mfa", schema = "auth")
public class UserMfa extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId; // FK -> auth.users

    @Column(name = "secret_enc")
    private byte[] secretEnc;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = Boolean.TRUE;

    @Column(name = "enrolled_at")
    private Instant enrolledAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "recovery_hashes")
    private JsonNode recoveryHashes;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public byte[] getSecretEnc() {
        return secretEnc;
    }

    public void setSecretEnc(byte[] secretEnc) {
        this.secretEnc = secretEnc;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }

    public void setEnrolledAt(Instant enrolledAt) {
        this.enrolledAt = enrolledAt;
    }

    public JsonNode getRecoveryHashes() {
        return recoveryHashes;
    }

    public void setRecoveryHashes(JsonNode recoveryHashes) {
        this.recoveryHashes = recoveryHashes;
    }
}
