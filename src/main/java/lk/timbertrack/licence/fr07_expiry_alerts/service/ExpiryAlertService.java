package lk.timbertrack.licence.fr07_expiry_alerts.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiringDocumentView;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-07 expiry alerts (frontend docs/api/fr-06-fr-07-proposed-contract.md, reference implementation alert-server.ts).
 * The job looks at every ACTIVE licence and permit once a day. Days are Colombo calendar days and a document is valid
 * THROUGH its expiry date. Band: 30 / 14 / 7 days or fewer, or EXPIRED once the date has passed. One alert per document,
 * per expiry date, per band; a missed run does not back-fill older bands, and a renewal (new expiry date) starts a new
 * cycle. Alerts are never deleted; the acknowledgement is stored and shared by everyone.
 */
@Service
public class ExpiryAlertService {

    public static final int EXPIRED = -1;

    /** Every watched document: company licences (FR-04), felling permits (FR-05), transport permits (FR-08). */
    private static final String DOCUMENTS = """
            SELECT 'COMPANY_LICENCE' AS kind, l.id, l.licence_no AS reference, l.issued_on, l.expires_on,
                   CASE WHEN l.status = 'ACTIVE' THEN 'ACTIVE' ELSE 'INACTIVE' END AS status
              FROM licence.company_licences l
            UNION ALL
            SELECT 'FELLING_PERMIT', p.id, p.permit_no, COALESCE(p.valid_from, p.issued_on), p.expires_on,
                   CASE WHEN p.status IN ('ACTIVE', 'SUSPENDED') THEN 'ACTIVE' ELSE 'INACTIVE' END
              FROM licence.felling_permits p
             WHERE p.expires_on IS NOT NULL
            UNION ALL
            SELECT 'TRANSPORT_PERMIT', t.id, t.permit_no, t.valid_from, t.valid_to,
                   CASE WHEN t.status IN ('ACTIVE', 'IN_TRANSIT') THEN 'ACTIVE' ELSE 'INACTIVE' END
              FROM licence.transport_permits t
             WHERE t.valid_to IS NOT NULL
            """;

    private static final String ALERT_COLUMNS = """
            SELECT a.id, a.document_kind, a.document_id, a.document_ref, a.holder, a.expires_on, a.threshold_days, a.created_at,
                   a.days_remaining, a.notification_status, a.acknowledged_at, u.full_name AS acknowledged_by_name
              FROM licence.expiry_alerts a
              LEFT JOIN auth.users u ON u.id = a.acknowledged_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final SettingsService settings;
    private final NotificationService notifications;

    public ExpiryAlertService(NamedParameterJdbcTemplate jdbc, AuditService audit, SettingsService settings, NotificationService notifications) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.settings = settings;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<ExpiringDocumentView> documents() {
        String holder = settings.companyName();
        return jdbc.query(DOCUMENTS + " ORDER BY expires_on, kind, id", Map.of(), (rs, i) -> new ExpiringDocumentView(
                rs.getString("kind") + "-" + rs.getLong("id"), rs.getString("reference"), rs.getString("kind"), String.valueOf(rs.getLong("id")),
                holder, rs.getObject("issued_on", LocalDate.class), rs.getObject("expires_on", LocalDate.class), rs.getString("status")));
    }

    /** Every alert ever raised, newest first. Filter: open = true for the ones nobody has acknowledged. */
    @Transactional(readOnly = true)
    public PageResponse<ExpiryAlertView> alerts(PageQuery page, Boolean open) {
        String where = Boolean.TRUE.equals(open) ? " WHERE a.acknowledged_at IS NULL" : Boolean.FALSE.equals(open) ? " WHERE a.acknowledged_at IS NOT NULL" : "";
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.expiry_alerts a" + where, Map.of(), Long.class);
        List<ExpiryAlertView> rows = jdbc.query(ALERT_COLUMNS + where + " ORDER BY a.created_at DESC, a.id DESC LIMIT :limit OFFSET :offset",
                new MapSqlParameterSource("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size()), (rs, i) -> view(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    /** Idempotent: acknowledging twice keeps the first person and time. */
    @Transactional
    public ExpiryAlertView acknowledge(Long id) {
        int changed = jdbc.update("""
                UPDATE licence.expiry_alerts SET acknowledged_at = now(), acknowledged_by = :me, updated_at = now(), updated_by = :me,
                       version = version + 1
                 WHERE id = :id AND acknowledged_at IS NULL
                """, new MapSqlParameterSource("id", id).addValue("me", CurrentUser.requireId()));
        ExpiryAlertView alert = jdbc.query(ALERT_COLUMNS + " WHERE a.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs))
                .stream().findFirst().orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Expiry alert " + id + " was not found"));
        if (changed > 0) {
            audit.record("ACKNOWLEDGE", "licence.expiry_alerts", id, null, Map.of("documentRef", String.valueOf(alert.documentRef())));
        }
        return alert;
    }

    /** The daily job. Returns how many new alerts were raised. Safe to run more than once a day. */
    @Transactional
    public int generate(LocalDate today) {
        String holder = settings.companyName();
        List<Doc> docs = jdbc.query(DOCUMENTS, Map.of(), (rs, i) -> new Doc(rs.getString("kind"), rs.getLong("id"), rs.getString("reference"),
                rs.getObject("expires_on", LocalDate.class), rs.getString("status")));
        int created = 0;
        for (Doc doc : docs) {
            if (!"ACTIVE".equals(doc.status()) || doc.expiresOn() == null) {
                continue;
            }
            int days = (int) ChronoUnit.DAYS.between(today, doc.expiresOn());
            Integer band = band(days);
            if (band == null) {
                continue;
            }
            List<Long> ids = jdbc.queryForList("""
                    INSERT INTO licence.expiry_alerts (document_kind, document_id, document_ref, holder, expires_on, threshold_days, days_remaining,
                                                       notification_status)
                    VALUES (:kind, :doc, :ref, :holder, :expires, :band, :days, 'PENDING')
                    ON CONFLICT (document_kind, document_id, expires_on, threshold_days) DO NOTHING
                    RETURNING id
                    """, new MapSqlParameterSource("kind", doc.kind()).addValue("doc", doc.id()).addValue("ref", doc.reference())
                    .addValue("holder", holder).addValue("expires", doc.expiresOn()).addValue("band", band).addValue("days", days), Long.class);
            for (Long id : ids) {
                created++;
                String status;
                try {
                    notifications.notifyRoles("permit-expiry", title(doc, days), message(doc, days), "/licence-permit/expiry-alerts",
                            "licence.expiry_alerts", id);
                    status = "SENT";
                } catch (RuntimeException ex) {
                    status = "FAILED";
                }
                jdbc.update("UPDATE licence.expiry_alerts SET notification_status = CAST(:s AS text), sent_at = CASE WHEN CAST(:s AS text) = 'SENT' THEN now() END WHERE id = :id",
                        new MapSqlParameterSource("s", status).addValue("id", id));
            }
        }
        return created;
    }

    // ---------------------------------------------------------------------------------------------------------

    private record Doc(String kind, Long id, String reference, LocalDate expiresOn, String status) {
    }

    /** null when more than 30 days away. Day 0 (expires today) is still "7 days or fewer". */
    static Integer band(int days) {
        if (days < 0) {
            return EXPIRED;
        }
        if (days <= 7) {
            return 7;
        }
        if (days <= 14) {
            return 14;
        }
        return days <= 30 ? 30 : null;
    }

    static String severity(int band) {
        return switch (band) {
            case EXPIRED -> "expired";
            case 7 -> "critical";
            case 14 -> "urgent";
            default -> "notice";
        };
    }

    private static String label(String kind) {
        return switch (kind) {
            case "COMPANY_LICENCE" -> "Company licence";
            case "FELLING_PERMIT" -> "Felling permit";
            default -> "Transport permit";
        };
    }

    private static String title(Doc doc, int days) {
        return days < 0 ? label(doc.kind()) + " " + doc.reference() + " has expired"
                : label(doc.kind()) + " " + doc.reference() + (days == 0 ? " expires today" : " expires in " + days + (days == 1 ? " day" : " days"));
    }

    private static String message(Doc doc, int days) {
        return (days < 0 ? "It expired on " : "It is valid through ") + doc.expiresOn() + ". Renew it to avoid blocked work (BR-06).";
    }

    private static ExpiryAlertView view(ResultSet rs) throws SQLException {
        int band = rs.getInt("threshold_days");
        return new ExpiryAlertView(String.valueOf(rs.getLong("id")), rs.getString("document_kind") + "-" + rs.getLong("document_id"),
                rs.getString("document_ref"), rs.getString("document_kind"), rs.getString("holder"), rs.getObject("expires_on", LocalDate.class),
                band == EXPIRED ? "EXPIRED" : band, severity(band), rs.getTimestamp("created_at").toInstant(),
                rs.getObject("days_remaining", Integer.class), rs.getString("notification_status"),
                rs.getTimestamp("acknowledged_at") == null ? null : rs.getTimestamp("acknowledged_at").toInstant(),
                rs.getString("acknowledged_by_name"));
    }
}
