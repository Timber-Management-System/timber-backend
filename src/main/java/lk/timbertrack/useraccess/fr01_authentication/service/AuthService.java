package lk.timbertrack.useraccess.fr01_authentication.service;

import lk.timbertrack.useraccess.fr01_authentication.api.dto.ChangePasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MeResponse;
import lk.timbertrack.useraccess.fr01_authentication.domain.LoginAttempt;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordHistory;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.LoginAttemptRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.PasswordHistoryRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserAccountRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-01 sign-in, sign-out, "who am I" and password change.
 * After 5 wrong passwords the account is locked for 15 minutes (users.locked_until). Every attempt is stored in
 * auth.login_attempts. Not built yet (TODO FR-01): MFA (TOTP), forgot / reset password, trusted devices.
 */
@Service
public class AuthService {

    static final int MAX_FAILED = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);
    static final int PASSWORD_HISTORY = 5;

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserAccountRepository users;
    private final LoginAttemptRepository attempts;
    private final PasswordHistoryRepository history;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;
    private final LoginRateLimiter rateLimiter;

    public AuthService(AuthenticationManager authenticationManager, SecurityContextRepository securityContextRepository,
            UserAccountRepository users, LoginAttemptRepository attempts, PasswordHistoryRepository history,
            PasswordEncoder passwordEncoder, AuditService audit, LoginRateLimiter rateLimiter) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.users = users;
        this.attempts = attempts;
        this.history = history;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.rateLimiter = rateLimiter;
    }

    public MeResponse login(LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        rateLimiter.check(ip);
        UserAccount user = users.findByEmailIgnoreCase(body.email()).orElse(null);
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        } catch (LockedException ex) {
            recordAttempt(user, body.email(), ip, false, "LOCKED");
            throw new ApiException(PlatformErrorCode.ACCOUNT_LOCKED, "This account is locked. Try again later or ask an admin.");
        } catch (DisabledException ex) {
            recordAttempt(user, body.email(), ip, false, "DISABLED");
            throw new ApiException(PlatformErrorCode.ACCOUNT_DISABLED, "This account is deactivated");
        } catch (AuthenticationException ex) {
            recordFailure(user, body.email(), ip);
            throw new ApiException(PlatformErrorCode.BAD_CREDENTIALS, "Wrong e-mail or password");
        }
        if (user != null) {
            user.setFailedCount(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(Instant.now());
            users.save(user);
        }
        recordAttempt(user, body.email(), ip, true, null);
        // TODO(FR-01): if the user has MFA enabled, keep them half signed-in here and ask for the TOTP code.

        HttpSession existing = request.getSession(false);
        if (existing != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return toMe((AppUserDetails) auth.getPrincipal());
    }

    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    public MeResponse me() {
        return toMe(CurrentUser.get().orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in")));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest body) {
        Long id = CurrentUser.requireId();
        UserAccount user = users.findById(id).orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        if (!passwordEncoder.matches(body.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(PlatformErrorCode.BAD_CREDENTIALS, "The current password is wrong");
        }
        checkStrength(body.newPassword());
        for (PasswordHistory old : history.findTop5ByUserIdOrderByChangedAtDesc(id)) {
            if (passwordEncoder.matches(body.newPassword(), old.getHash())) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Do not reuse one of your last " + PASSWORD_HISTORY + " passwords");
            }
        }
        PasswordHistory previous = new PasswordHistory();
        previous.setUserId(id);
        previous.setHash(user.getPasswordHash());
        previous.setChangedAt(Instant.now());
        history.save(previous);
        user.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        user.setPasswordChanged(Instant.now());
        users.save(user);
        audit.record("PASSWORD_CHANGE", "auth.users", id, null, null);
    }

    static void checkStrength(String password) {
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (password.length() < 12 || !letter || !digit) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Use at least 12 characters with letters and numbers");
        }
    }

    private void recordFailure(UserAccount user, String email, String ip) {
        if (user != null) {
            int failed = (user.getFailedCount() == null ? 0 : user.getFailedCount()) + 1;
            user.setFailedCount(failed);
            if (failed >= MAX_FAILED) {
                user.setLockedUntil(Instant.now().plus(LOCK_TIME));
            }
            users.save(user);
        }
        recordAttempt(user, email, ip, false, "BAD_CREDENTIALS");
    }

    private void recordAttempt(UserAccount user, String email, String ip, boolean success, String reason) {
        LoginAttempt attempt = new LoginAttempt();
        attempt.setUserId(user == null ? null : user.getId());
        attempt.setEmail(email);
        attempt.setIp(ip);
        attempt.setSuccess(success);
        attempt.setReason(reason);
        attempt.setAttemptedAt(Instant.now());
        attempts.save(attempt);
    }

    static MeResponse toMe(AppUserDetails user) {
        List<String> names = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        List<String> roles = names.stream().filter(a -> a.startsWith(Permissions.ROLE_PREFIX))
                .map(a -> a.substring(Permissions.ROLE_PREFIX.length())).sorted().toList();
        List<String> permissions = names.stream().filter(a -> a.startsWith(Permissions.PERM_PREFIX))
                .map(Permissions::display).sorted().toList();
        return new MeResponse(user.getId(), user.getEmail(), user.getFullName(), user.getCustomerId(), roles, permissions);
    }
}
