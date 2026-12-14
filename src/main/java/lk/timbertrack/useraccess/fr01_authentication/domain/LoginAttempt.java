package lk.timbertrack.useraccess.fr01_authentication.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import org.hibernate.annotations.ColumnTransformer;

/**
 * Table auth.login_attempts (FR-01 Authentication and roles).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "login_attempts", schema = "auth")
public class LoginAttempt extends BaseEntity {

    @Column(name = "user_id")
    private Long userId; // FK -> auth.users

    @Column(name = "email")
    private String email;

    @ColumnTransformer(write = "?::inet")
    @Column(name = "ip")
    private String ip;

    @Column(name = "success", nullable = false)
    private Boolean success = Boolean.FALSE;

    @Column(name = "reason")
    private String reason;

    @Column(name = "attempted_at")
    private Instant attemptedAt;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }

    public void setAttemptedAt(Instant attemptedAt) {
        this.attemptedAt = attemptedAt;
    }
}
