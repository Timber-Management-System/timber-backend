package lk.timbertrack.useraccess.fr01_authentication.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.ChangePasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MeResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MfaEnrolResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MfaVerifyRequest;
import lk.timbertrack.useraccess.fr01_authentication.domain.LoginAttempt;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.LoginAttemptRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserAccountRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.security.web.authentication.SpringSessionRememberMeServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-01 sign-in (e-mail or employee ID), MFA step, sign-out, "who am I" and password change.
 * After 5 wrong passwords or codes the account is locked for 15 minutes (users.locked_until). Every attempt is stored
 * in auth.login_attempts and every sign-in, sign-out and password change in the audit log (FR-01.15).
 * Sign-in with MFA: the password step keeps only the user id in a fresh session ("half signed in", 5 minutes); the
 * session is replaced and the user is signed in when POST /auth/mfa/verify gets a good code.
 */
@Service
public class AuthService {

    static final int MAX_FAILED = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);
    static final Duration MFA_PENDING_TIME = Duration.ofMinutes(5);
    static final Duration REMEMBER_TIME = Duration.ofDays(30);

    /** Session flag read by the password-change guard (FR-01.12). */
    public static final String MUST_CHANGE_ATTR = "tms.mustChangePassword";
    static final String PENDING_USER = "tms.mfa.userId";
    static final String PENDING_REMEMBER = "tms.mfa.remember";
    static final String PENDING_AT = "tms.mfa.startedAt";
    static final String PENDING_FAILURES = "tms.mfa.failures";

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AppUserDetailsService userDetails;
    private final UserAccountRepository users;
    private final LoginAttemptRepository attempts;
    private final PasswordService passwords;
    private final MfaService mfa;
    private final AuditService audit;
    private final LoginRateLimiter rateLimiter;
    private final JdbcTemplate jdbc;

    public AuthService(AuthenticationManager authenticationManager, SecurityContextRepository securityContextRepository,
            AppUserDetailsService userDetails, UserAccountRepository users, LoginAttemptRepository attempts,
            PasswordService passwords, MfaService mfa, AuditService audit, LoginRateLimiter rateLimiter, JdbcTemplate jdbc) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userDetails = userDetails;
        this.users = users;
        this.attempts = attempts;
        this.passwords = passwords;
        this.mfa = mfa;
        this.audit = audit;
        this.rateLimiter = rateLimiter;
        this.jdbc = jdbc;
    }

    /** FR-01.1 to FR-01.6. Returns next = MFA when an authenticator code is still needed. */
    public LoginResponse login(LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        rateLimiter.check(ip);
        String identifier = body.identifier().trim();
        UserAccount user = findByIdentifier(identifier);
        String username = user == null ? identifier : user.getEmail();
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, body.password()));
        } catch (LockedException ex) {
            recordAttempt(user, identifier, ip, false, "LOCKED");
            throw new ApiException(PlatformErrorCode.ACCOUNT_LOCKED, "This account is locked. Try again later or ask an admin.");
        } catch (DisabledException ex) {
            recordAttempt(user, identifier, ip, false, "DEACTIVATED");
            throw new ApiException(AuthErrorCode.ACCOUNT_DEACTIVATED, "This account is deactivated. Ask an admin.");
        } catch (AuthenticationException ex) {
            recordFailure(user, identifier, ip, "BAD_CREDENTIALS");
            throw new ApiException(AuthErrorCode.INVALID_CREDENTIALS, "Wrong e-mail, employee ID or password");
        }
        if (user == null) {
            user = users.findByEmailIgnoreCase(username).orElseThrow(() -> new ApiException(AuthErrorCode.INVALID_CREDENTIALS,
                    "Wrong e-mail, employee ID or password"));
        }
        user.setFailedCount(0);
        user.setLockedUntil(null);
        user = users.save(user);
        boolean remember = Boolean.TRUE.equals(body.remember());

        if (mfa.isEnrolled(user.getId()) && !mfa.isTrustedDevice(user.getId(), request)) {
            HttpSession session = freshSession(request);
            session.setAttribute(PENDING_USER, user.getId());
            session.setAttribute(PENDING_REMEMBER, remember);
            session.setAttribute(PENDING_AT, Instant.now().toEpochMilli());
            session.setAttribute(PENDING_FAILURES, 0);
            session.setMaxInactiveInterval((int) MFA_PENDING_TIME.toSeconds());
            recordAttempt(user, identifier, ip, true, "MFA_PENDING");
            return LoginResponse.mfa();
        }
        return completeSignIn(user, (AppUserDetails) auth.getPrincipal(), remember, identifier, request, response);
    }

    /**
     * FR-01.4. During sign-in: checks the authenticator or backup code and finishes the sign-in. Signed in with an
     * unconfirmed enrolment: confirms it and switches MFA on.
     */
    public LoginResponse verifyMfa(MfaVerifyRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        rateLimiter.check(ip);
        HttpSession session = request.getSession(false);
        Long pendingId = session == null ? null : (Long) session.getAttribute(PENDING_USER);
        if (pendingId == null) {
            Long me = CurrentUser.idOrNull();
            if (me == null) {
                throw new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Sign in again");
            }
            mfa.confirmEnrolment(me, body.code());
            audit.record("MFA_ENABLED", "auth.users", me, null, null);
            return LoginResponse.done(me());
        }

        Long startedAt = (Long) session.getAttribute(PENDING_AT);
        if (startedAt == null || Instant.ofEpochMilli(startedAt).plus(MFA_PENDING_TIME).isBefore(Instant.now())) {
            session.invalidate();
            throw new ApiException(AuthErrorCode.INVALID_CODE, "The sign-in took too long. Sign in again.");
        }
        UserAccount user = users.findById(pendingId).orElse(null);
        if (user == null) {
            session.invalidate();
            throw new ApiException(AuthErrorCode.INVALID_CREDENTIALS, "Sign in again");
        }
        boolean backup = Boolean.TRUE.equals(body.backupCode());
        if (!mfa.verify(user.getId(), body.code(), backup)) {
            int failures = session.getAttribute(PENDING_FAILURES) instanceof Integer n ? n + 1 : 1;
            recordFailure(user, user.getEmail(), ip, "BAD_MFA_CODE");
            if (failures >= MAX_FAILED) {
                session.invalidate();
                throw new ApiException(AuthErrorCode.INVALID_CODE, "Too many wrong codes. Sign in again.");
            }
            session.setAttribute(PENDING_FAILURES, failures);
            throw new ApiException(AuthErrorCode.INVALID_CODE, "The code is not correct");
        }
        AppUserDetails details = (AppUserDetails) userDetails.loadUserByUsername(user.getEmail());
        details.eraseCredentials();
        if (!details.isEnabled()) {
            session.invalidate();
            throw new ApiException(AuthErrorCode.ACCOUNT_DEACTIVATED, "This account is deactivated. Ask an admin.");
        }
        if (!details.isAccountNonLocked()) {
            session.invalidate();
            throw new ApiException(PlatformErrorCode.ACCOUNT_LOCKED, "This account is locked. Try again later or ask an admin.");
        }
        boolean remember = Boolean.TRUE.equals(session.getAttribute(PENDING_REMEMBER));
        LoginResponse out = completeSignIn(user, details, remember, user.getEmail(), request, response);
        if (backup) {
            audit.record("MFA_BACKUP_CODE_USED", "auth.users", user.getId(), null, null);
        }
        if (Boolean.TRUE.equals(body.trustDevice())) {
            mfa.trustDevice(user.getId(), request, response);
        }
        return out;
    }

    /** Starts authenticator enrolment for the signed-in user. */
    public MfaEnrolResponse enrolMfa() {
        UserAccount user = currentUser();
        MfaService.Enrolment e = mfa.startEnrolment(user);
        audit.record("MFA_ENROLMENT_STARTED", "auth.users", user.getId(), null, null);
        return new MfaEnrolResponse(e.secret(), e.otpauthUri(), e.qrCodeDataUri(), e.backupCodes());
    }

    public void logout(HttpServletRequest request) {
        Long id = CurrentUser.idOrNull();
        if (id != null) {
            audit.record("LOGOUT", "auth.users", id, null, null);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @Transactional(readOnly = true)
    public MeResponse me() {
        AppUserDetails details = CurrentUser.get().orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        UserAccount user = users.findById(details.getId())
                .orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        return toMe(details, user);
    }

    /** FR-01.11: also ends the "must change password" state (FR-01.12). */
    @Transactional
    public void changePassword(ChangePasswordRequest body, HttpServletRequest request) {
        UserAccount user = currentUser();
        if (!passwords.matches(body.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(AuthErrorCode.WRONG_CURRENT_PASSWORD, "The current password is wrong");
        }
        passwords.setPassword(user, body.newPassword(), false);
        users.save(user);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(MUST_CHANGE_ATTR);
        }
        audit.record("PASSWORD_CHANGE", "auth.users", user.getId(), null, null);
    }

    private LoginResponse completeSignIn(UserAccount user, AppUserDetails details, boolean remember, String identifier,
            HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = freshSession(request);
        if (remember) {
            session.setMaxInactiveInterval((int) REMEMBER_TIME.toSeconds());
            request.setAttribute(SpringSessionRememberMeServices.REMEMBER_ME_LOGIN_ATTR, Boolean.TRUE);
        }
        if (Boolean.TRUE.equals(user.getMustChangePassword())) {
            session.setAttribute(MUST_CHANGE_ATTR, Boolean.TRUE);
        }
        session.setAttribute(ProfileService.DEVICE_ATTR, ProfileService.deviceOf(request.getHeader("User-Agent")));
        session.setAttribute(ProfileService.ADDRESS_ATTR, request.getRemoteAddr());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(details, null, details.getAuthorities()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        user.setLastLoginAt(Instant.now());
        UserAccount saved = users.save(user);
        recordAttempt(saved, identifier, request.getRemoteAddr(), true, null);
        audit.record("LOGIN", "auth.users", saved.getId(), null, null);
        return LoginResponse.done(toMe(details, saved));
    }

    /** Drops any old session (session fixation, a half-finished MFA step) and starts a new one. */
    private static HttpSession freshSession(HttpServletRequest request) {
        HttpSession existing = request.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }
        return request.getSession(true);
    }

    private UserAccount findByIdentifier(String identifier) {
        if (identifier.contains("@")) {
            return users.findByEmailIgnoreCase(identifier).orElse(null);
        }
        return users.findByEmployeeIdIgnoreCase(identifier).orElse(null);
    }

    private UserAccount currentUser() {
        Long id = CurrentUser.requireId();
        return users.findById(id).orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
    }

    MeResponse toMe(AppUserDetails details, UserAccount user) {
        List<String> names = details.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        List<String> roles = names.stream().filter(a -> a.startsWith(Permissions.ROLE_PREFIX))
                .map(a -> a.substring(Permissions.ROLE_PREFIX.length())).sorted().toList();
        List<String> permissions = names.stream().filter(a -> a.startsWith(Permissions.PERM_PREFIX))
                .map(Permissions::display).sorted().toList();
        String role = roles.contains("ADMIN") ? "ADMIN" : roles.isEmpty() ? null : roles.get(0);
        boolean enrolled = mfa.isEnrolled(user.getId());
        boolean roleNeedsMfa = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id AND r.active
                                WHERE ur.user_id = ? AND r.mfa_required)
                """, Boolean.class, user.getId()));
        boolean setupRequired = !enrolled && (Boolean.TRUE.equals(user.getMfaRequired()) || roleNeedsMfa);
        return new MeResponse(user.getId(), user.getEmail(), user.getFullName(), user.getEmployeeId(), user.getSiteTeam(),
                user.getLanguage(), user.getCustomerId(), role, roles, permissions, enrolled, setupRequired,
                Boolean.TRUE.equals(user.getMustChangePassword()));
    }

    private void recordFailure(UserAccount user, String identifier, String ip, String reason) {
        if (user != null) {
            UserAccount fresh = users.findById(user.getId()).orElse(user);
            int failed = (fresh.getFailedCount() == null ? 0 : fresh.getFailedCount()) + 1;
            fresh.setFailedCount(failed);
            if (failed >= MAX_FAILED) {
                fresh.setLockedUntil(Instant.now().plus(LOCK_TIME));
            }
            users.save(fresh);
            audit.record("LOGIN_FAILED", "auth.users", fresh.getId(), null, null);
        }
        recordAttempt(user, identifier, ip, false, reason);
    }

    private void recordAttempt(UserAccount user, String identifier, String ip, boolean success, String reason) {
        LoginAttempt attempt = new LoginAttempt();
        attempt.setUserId(user == null ? null : user.getId());
        attempt.setEmail(user == null ? (identifier.contains("@") ? identifier : null) : user.getEmail());
        attempt.setIp(ip);
        attempt.setSuccess(success);
        attempt.setReason(reason);
        attempt.setAttemptedAt(Instant.now());
        attempts.save(attempt);
    }
}
