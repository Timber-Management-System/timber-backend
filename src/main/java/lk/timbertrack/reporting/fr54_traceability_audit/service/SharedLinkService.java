package lk.timbertrack.reporting.fr54_traceability_audit.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.SharedLinkInput;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.SharedLinkView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * S-19.9 share the traceability record read-only with a regulator or an external auditor, who signs in with an
 * Auditor account. Sharing and revoking are for whoever approves permits or sales (LICENCES_PERMITS or CUSTOMERS_SALES
 * APPROVE), never the Auditor. Every share and revocation is audited; shares are never deleted (BR-09).
 */
@Service
public class SharedLinkService {

    public static final String TABLE = "reporting.trace_shares";
    public static final int MAX_DAYS = 30;
    public static final String ALL = "ALL";
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Set<String> SHARERS = Set.of(Permissions.authority(Area.LICENCES_PERMITS, Action.APPROVE),
            Permissions.authority(Area.CUSTOMERS_SALES, Action.APPROVE));

    private static final String SELECT = """
            SELECT s.id, s.recipient, s.email, s.scope, s.expires_on, s.created_at, s.revoked_at,
                   COALESCE(c.full_name, 'System') AS created_by_name, r.full_name AS revoked_by_name
              FROM reporting.trace_shares s
              LEFT JOIN auth.users c ON c.id = s.created_by
              LEFT JOIN auth.users r ON r.id = s.revoked_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;

    public SharedLinkService(NamedParameterJdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    /** Every share, newest first. */
    @Transactional(readOnly = true)
    public List<SharedLinkView> list() {
        requireSharer();
        return jdbc.query(SELECT + " ORDER BY s.created_at DESC, s.id DESC LIMIT 500", Map.of(), (rs, i) -> view(rs));
    }

    @Transactional
    public SharedLinkView create(SharedLinkInput in) {
        requireSharer();
        String recipient = in.recipient() == null ? "" : in.recipient().trim();
        String email = in.email() == null ? "" : in.email().trim();
        if (recipient.isEmpty() || recipient.length() > 200 || !EMAIL.matcher(email).matches() || email.length() > 254) {
            throw new ApiException(TraceErrorCode.INVALID_RECIPIENT, "Enter the recipient's name and a valid email address");
        }
        LocalDate today = CompanyClock.today();
        if (in.expiresOn() == null || !in.expiresOn().isAfter(today) || in.expiresOn().isAfter(today.plusDays(MAX_DAYS))) {
            throw new ApiException(TraceErrorCode.INVALID_EXPIRY, "Access must end after today and within " + MAX_DAYS + " days",
                    Map.of("maxDays", MAX_DAYS));
        }
        String scope = scope(in.scope());
        Long id = jdbc.queryForObject("""
                INSERT INTO reporting.trace_shares (recipient, email, scope, expires_on, created_by, updated_by)
                VALUES (:recipient, :email, :scope, :expires, :by, :by) RETURNING id
                """, new MapSqlParameterSource("recipient", recipient).addValue("email", email).addValue("scope", scope)
                .addValue("expires", in.expiresOn()).addValue("by", CurrentUser.idOrNull()), Long.class);
        SharedLinkView created = load(id);
        audit.record("SHARE", TABLE, id, null, Map.of("recipient", recipient, "email", email, "scope", scope, "expiresOn", in.expiresOn().toString()));
        return created;
    }

    @Transactional
    public SharedLinkView revoke(Long id) {
        requireSharer();
        SharedLinkView before = load(id);
        if (before.revokedAt() != null) {
            throw new ApiException(TraceErrorCode.ALREADY_REVOKED, "This share was already revoked");
        }
        jdbc.update("""
                UPDATE reporting.trace_shares SET revoked_at = now(), revoked_by = :by, updated_by = :by, updated_at = now(), version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", id).addValue("by", CurrentUser.requireId()));
        SharedLinkView after = load(id);
        audit.record("REVOKE", TABLE, id, Map.of("revokedAt", "null"), Map.of("revokedAt", after.revokedAt().toString()));
        return after;
    }

    /** ALL, or the number of an approved felling permit (stored as the permit's own number). */
    private String scope(String value) {
        String scope = value == null ? "" : value.trim();
        if (scope.equalsIgnoreCase(ALL)) {
            return ALL;
        }
        List<String> permit = jdbc.queryForList("""
                SELECT permit_no FROM licence.felling_permits
                 WHERE upper(permit_no) = :no AND status IN ('ACTIVE', 'SUSPENDED', 'EXPIRED', 'CLOSED')
                """, Map.of("no", scope.toUpperCase(Locale.ROOT)), String.class);
        if (permit.isEmpty()) {
            throw new ApiException(TraceErrorCode.INVALID_SCOPE, "Choose ALL or an approved felling permit");
        }
        return permit.get(0);
    }

    private SharedLinkView load(Long id) {
        List<SharedLinkView> rows = jdbc.query(SELECT + " WHERE s.id = :id", Map.of("id", id), (rs, i) -> view(rs));
        if (rows.isEmpty()) {
            throw new NotFoundException("shared link", id);
        }
        return rows.get(0);
    }

    private static SharedLinkView view(ResultSet rs) throws SQLException {
        Timestamp revoked = rs.getTimestamp("revoked_at");
        return new SharedLinkView(String.valueOf(rs.getLong("id")), rs.getString("recipient"), rs.getString("email"), rs.getString("scope"),
                rs.getObject("expires_on", LocalDate.class), rs.getString("created_by_name"), rs.getTimestamp("created_at").toInstant(),
                revoked == null ? null : revoked.toInstant(), rs.getString("revoked_by_name"));
    }

    /** 401 when not signed in; 403 unless the user approves permits or sales and is not the Auditor. */
    private static void requireSharer() {
        var user = CurrentUser.get().orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        List<String> authorities = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        if (authorities.contains(Permissions.ROLE_PREFIX + "AUDITOR") || authorities.stream().noneMatch(SHARERS::contains)) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "Only whoever approves permits or sales can share the traceability record");
        }
    }
}
