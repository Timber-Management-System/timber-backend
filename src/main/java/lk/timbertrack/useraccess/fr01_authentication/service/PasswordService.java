package lk.timbertrack.useraccess.fr01_authentication.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordHistory;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.PasswordHistoryRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Sets passwords the same way everywhere (change, reset, invite, admin reset): policy check, no reuse of the
 * current or the last {@value #HISTORY} passwords, the old hash kept in auth.password_history. The caller saves the user.
 */
@Service
public class PasswordService {

    static final int HISTORY = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PasswordEncoder passwordEncoder;
    private final PasswordHistoryRepository history;

    public PasswordService(PasswordEncoder passwordEncoder, PasswordHistoryRepository history) {
        this.passwordEncoder = passwordEncoder;
        this.history = history;
    }

    public boolean matches(String raw, String hash) {
        return raw != null && hash != null && passwordEncoder.matches(raw, hash);
    }

    /** Checks the policy and the history, then stores the new hash. mustChange = the user has to change it at next sign-in. */
    public void setPassword(UserAccount user, String raw, boolean mustChange) {
        PasswordPolicy.check(raw);
        if (user.getId() != null) {
            if (matches(raw, user.getPasswordHash())) {
                throw new ApiException(AuthErrorCode.PASSWORD_POLICY, "Choose a password you have not used before");
            }
            for (PasswordHistory old : history.findTop5ByUserIdOrderByChangedAtDesc(user.getId())) {
                if (matches(raw, old.getHash())) {
                    throw new ApiException(AuthErrorCode.PASSWORD_POLICY, "Do not reuse one of your last " + HISTORY + " passwords");
                }
            }
            if (user.getPasswordHash() != null) {
                PasswordHistory previous = new PasswordHistory();
                previous.setUserId(user.getId());
                previous.setHash(user.getPasswordHash());
                previous.setChangedAt(Instant.now());
                history.save(previous);
            }
        }
        user.setPasswordHash(passwordEncoder.encode(raw));
        user.setPasswordChanged(Instant.now());
        user.setMustChangePassword(mustChange);
    }

    /** A hash nobody can sign in with: used for invited users until they set their own password. */
    public String unusableHash() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return passwordEncoder.encode(Base64.getEncoder().encodeToString(bytes));
    }
}
