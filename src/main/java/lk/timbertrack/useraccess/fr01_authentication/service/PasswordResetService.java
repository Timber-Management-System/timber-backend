package lk.timbertrack.useraccess.fr01_authentication.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.useraccess.fr01_authentication.domain.LoginAttempt;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordResetToken;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.LoginAttemptRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.PasswordResetTokenRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-01.10 forgot / reset password and the FR-02 invite and admin "send link" e-mails.
 * A 6-digit code is e-mailed; only SHA-256(user id + code) is stored. A code works once and expires (30 minutes,
 * 24 hours for an invite). Asking again cancels older codes. After 5 wrong codes in 30 minutes every open code of
 * that user is cancelled. The forgot answer is the same whether or not the e-mail exists.
 */
@Service
public class PasswordResetService {

    static final Duration RESET_TIME = Duration.ofMinutes(30);
    static final Duration INVITE_TIME = Duration.ofHours(24);
    static final int MAX_WRONG_CODES = 5;
    static final String BAD_CODE = "BAD_RESET_CODE";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository users;
    private final PasswordResetTokenRepository tokens;
    private final LoginAttemptRepository attempts;
    private final PasswordService passwords;
    private final LoginRateLimiter rateLimiter;
    private final AccessMailer mailer;
    private final AuditService audit;
    private final TransactionTemplate tx;

    public PasswordResetService(UserAccountRepository users, PasswordResetTokenRepository tokens, LoginAttemptRepository attempts,
            PasswordService passwords, LoginRateLimiter rateLimiter, AccessMailer mailer, AuditService audit, TransactionTemplate tx) {
        this.users = users;
        this.tokens = tokens;
        this.attempts = attempts;
        this.passwords = passwords;
        this.rateLimiter = rateLimiter;
        this.mailer = mailer;
        this.audit = audit;
        this.tx = tx;
    }

    /** FR-01.10: e-mails a code if the account exists and is not deactivated. Always returns normally. */
    public void forgot(String email, String ip) {
        rateLimiter.check(ip);
        users.findByEmailIgnoreCase(email.trim())
                .filter(u -> !"DEACTIVATED".equals(u.getStatus()))
                .ifPresent(u -> tx.executeWithoutResult(s -> {
                    issueAndSend(u, false, ip);
                    audit.record("PASSWORD_RESET_REQUESTED", "auth.users", u.getId(), null, null);
                }));
    }

    /** FR-02.3 / FR-02.5: e-mails an invite or a reset code for a user. Call inside the caller's transaction. */
    public void issueAndSend(UserAccount user, boolean invite, String ip) {
        Duration validFor = invite ? INVITE_TIME : RESET_TIME;
        String code = issue(user.getId(), validFor, ip);
        mailer.sendCode(user, code, validFor, invite);
    }

    /** FR-01.10 / FR-01.11: sets a new password with a valid code. Also clears a sign-in lock (not an admin lock). */
    public void reset(String email, String code, String newPassword, String ip) {
        rateLimiter.check(ip);
        UserAccount user = users.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null || "DEACTIVATED".equals(user.getStatus())) {
            throw invalid();
        }
        Instant now = Instant.now();
        if (attempts.countByUserIdAndReasonAndAttemptedAtAfter(user.getId(), BAD_CODE, now.minus(RESET_TIME)) >= MAX_WRONG_CODES) {
            tx.executeWithoutResult(s -> cancelOpenCodes(user.getId(), now));
            throw new ApiException(AuthErrorCode.INVALID_CODE, "Too many wrong codes. Ask for a new code.");
        }
        PasswordResetToken token = tokens.findByTokenHash(hash(user.getId(), code.trim()))
                .filter(t -> user.getId().equals(t.getUserId()) && t.getUsedAt() == null
                        && t.getExpiresAt() != null && t.getExpiresAt().isAfter(now))
                .orElse(null);
        if (token == null) {
            recordBadCode(user, ip, now);
            throw invalid();
        }
        tx.executeWithoutResult(s -> {
            UserAccount fresh = users.findById(user.getId()).orElseThrow(PasswordResetService::invalid);
            passwords.setPassword(fresh, newPassword, false);
            fresh.setFailedCount(0);
            fresh.setLockedUntil(null);
            users.save(fresh);
            PasswordResetToken used = tokens.findById(token.getId()).orElseThrow(PasswordResetService::invalid);
            used.setUsedAt(now);
            tokens.save(used);
            audit.record("PASSWORD_RESET", "auth.users", fresh.getId(), null, null);
        });
    }

    private String issue(Long userId, Duration validFor, String ip) {
        Instant now = Instant.now();
        cancelOpenCodes(userId, now);
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(userId);
        token.setTokenHash(hash(userId, code));
        token.setExpiresAt(now.plus(validFor));
        token.setRequestIp(ip);
        tokens.save(token);
        return code;
    }

    private void cancelOpenCodes(Long userId, Instant now) {
        for (PasswordResetToken open : tokens.findByUserIdAndUsedAtIsNull(userId)) {
            open.setUsedAt(now);
            tokens.save(open);
        }
    }

    private void recordBadCode(UserAccount user, String ip, Instant now) {
        LoginAttempt attempt = new LoginAttempt();
        attempt.setUserId(user.getId());
        attempt.setEmail(user.getEmail());
        attempt.setIp(ip);
        attempt.setSuccess(false);
        attempt.setReason(BAD_CODE);
        attempt.setAttemptedAt(now);
        attempts.save(attempt);
    }

    static String hash(Long userId, String code) {
        return MfaService.sha256(userId + ":" + code);
    }

    private static ApiException invalid() {
        return new ApiException(AuthErrorCode.INVALID_CODE, "The code is wrong or has expired. Ask for a new code.");
    }
}
