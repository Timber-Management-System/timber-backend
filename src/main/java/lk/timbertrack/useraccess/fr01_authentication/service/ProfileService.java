package lk.timbertrack.useraccess.fr01_authentication.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.DeviceSessionResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MyProfileRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MyProfileResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-01 S-13.7 My profile: the signed-in user's own details and settings, and the devices they are signed in on.
 * Sessions live in auth.spring_session (Spring Session JDBC), indexed by the user's e-mail.
 */
@Service
public class ProfileService {

    /** Session attributes written at sign-in, shown on the Active sessions card. */
    public static final String DEVICE_ATTR = "tms.device";
    public static final String ADDRESS_ATTR = "tms.address";

    private final JdbcTemplate jdbc;
    private final AuthService auth;
    private final AuditService audit;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public ProfileService(JdbcTemplate jdbc, AuthService auth, AuditService audit,
            FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.jdbc = jdbc;
        this.auth = auth;
        this.audit = audit;
        this.sessions = sessions;
    }

    @Transactional(readOnly = true)
    public MyProfileResponse profile() {
        Long me = CurrentUser.requireId();
        String role = auth.me().role();
        return jdbc.queryForObject("""
                SELECT full_name, employee_id, email, phone, site_team, language, notify_in_app, notify_email, notify_sms
                  FROM auth.users WHERE id = ?
                """, (rs, i) -> new MyProfileResponse(rs.getString("full_name"), nz(rs.getString("employee_id")), rs.getString("email"),
                nz(rs.getString("phone")), role, nz(rs.getString("site_team")), rs.getString("language"),
                new MyProfileResponse.Notify(rs.getBoolean("notify_in_app"), rs.getBoolean("notify_email"), rs.getBoolean("notify_sms"))),
                me);
    }

    @Transactional
    public void saveProfile(MyProfileRequest body) {
        Long me = CurrentUser.requireId();
        MyProfileResponse before = profile();
        String mobile = body.mobile() == null || body.mobile().isBlank() ? null : body.mobile().trim();
        jdbc.update("""
                UPDATE auth.users SET phone = ?, language = ?, notify_in_app = ?, notify_email = ?, notify_sms = ?,
                       version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, mobile, body.language(), body.notifications().inApp(), body.notifications().email(), body.notifications().sms(), me, me);
        audit.record("PROFILE", "auth.users", me,
                Map.of("mobile", before.mobile(), "language", before.language(), "notify", before.notifications()),
                Map.of("mobile", mobile == null ? "" : mobile, "language", body.language(), "notify", body.notifications()));
    }

    /** The user's signed-in devices, the current one first. */
    public List<DeviceSessionResponse> sessions(HttpServletRequest request) {
        String email = currentEmail();
        String currentId = currentSessionId(request);
        return sessions.findByPrincipalName(email).values().stream()
                .map(s -> new DeviceSessionResponse(publicId(s.getId()), text(s.getAttribute(DEVICE_ATTR), "Unknown device"),
                        text(s.getAttribute(ADDRESS_ATTR), ""), s.getLastAccessedTime(), s.getId().equals(currentId)))
                .sorted(Comparator.comparing(DeviceSessionResponse::current).reversed()
                        .thenComparing(DeviceSessionResponse::lastActive, Comparator.reverseOrder()))
                .toList();
    }

    /** Signs out one of the user's other devices. The current device signs out with POST /auth/logout. */
    public void signOut(String id, HttpServletRequest request) {
        String email = currentEmail();
        String currentId = currentSessionId(request);
        String sessionId = sessions.findByPrincipalName(email).keySet().stream().filter(k -> publicId(k).equals(id)).findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "That session is not signed in any more"));
        if (sessionId.equals(currentId)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Use Sign out to end the session on this device");
        }
        sessions.deleteById(sessionId);
        audit.record("SESSION_SIGN_OUT", "auth.users", CurrentUser.requireId(), null, Map.of("session", id));
    }

    /** "Chrome · Windows" from a User-Agent header. */
    public static String deviceOf(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown device";
        }
        String ua = userAgent.toLowerCase();
        String browser = ua.contains("edg/") ? "Edge" : ua.contains("opr/") ? "Opera" : ua.contains("firefox/") ? "Firefox"
                : ua.contains("chrome/") ? "Chrome" : ua.contains("safari/") ? "Safari" : "Browser";
        String system = ua.contains("android") ? "Android" : ua.contains("iphone") || ua.contains("ipad") ? "iOS"
                : ua.contains("windows") ? "Windows" : ua.contains("mac os") ? "macOS" : ua.contains("linux") ? "Linux" : "Other";
        return browser + " · " + system;
    }

    private String currentEmail() {
        Long me = CurrentUser.requireId();
        return jdbc.queryForObject("SELECT email FROM auth.users WHERE id = ?", String.class, me);
    }

    private static String currentSessionId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : session.getId();
    }

    /** A stable reference to a session that does not reveal the session id itself. */
    static String publicId(String sessionId) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sessionId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String text(Object value, String fallback) {
        return value instanceof String s && !s.isBlank() ? s : fallback;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
