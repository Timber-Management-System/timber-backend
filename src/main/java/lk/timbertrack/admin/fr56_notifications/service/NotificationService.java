package lk.timbertrack.admin.fr56_notifications.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.api.dto.MarkReadRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationView;
import lk.timbertrack.admin.fr56_notifications.api.dto.UnreadCountResponse;
import lk.timbertrack.admin.fr56_notifications.service.NotificationEvents.EventType;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-56 Notifications. Two sides:
 * <ul>
 * <li>the signed-in user's own notifications: list, read, clear, unread count, menu badges (FR-56.2, FR-56.3);</li>
 * <li>{@link #notifyRoles} / {@link #notifyUsers} for every other module and job: one notification per receiving
 * user, following the event's roles and each user's channel choices and quiet hours (FR-56.1, FR-56.4, FR-56.5).</li>
 * </ul>
 * Notifications are never deleted (BR-09): "clear" only hides them for their user.
 */
@Service
public class NotificationService {

    private static final String VIEW_COLUMNS = """
            SELECT n.id, lower(n.severity) AS level, n.module, n.event, n.title, n.body, n.created_at, n.read_at, n.link,
                   n.email_status
              FROM admin.notifications n
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final NotificationMailer mailer;

    public NotificationService(NamedParameterJdbcTemplate jdbc, NotificationMailer mailer) {
        this.jdbc = jdbc;
        this.mailer = mailer;
    }

    // ---- the signed-in user's notifications -------------------------------------------------------------------

    /** FR-56.2: my notifications, newest first. Filters: unread=true, module. */
    @Transactional(readOnly = true)
    public PageResponse<NotificationView> mine(PageQuery page, Boolean unread, String module) {
        MapSqlParameterSource p = new MapSqlParameterSource("me", CurrentUser.requireId());
        StringBuilder where = new StringBuilder(" WHERE n.user_id = :me AND n.cleared_at IS NULL");
        if (Boolean.TRUE.equals(unread)) {
            where.append(" AND n.read_at IS NULL");
        }
        if (module != null && !module.isBlank()) {
            where.append(" AND lower(n.module) = :module");
            p.addValue("module", module.trim().toLowerCase(Locale.ROOT));
        }
        Long total = jdbc.queryForObject("SELECT count(*) FROM admin.notifications n" + where, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<NotificationView> rows = jdbc.query(VIEW_COLUMNS + where + " ORDER BY n.created_at DESC, n.id DESC LIMIT :limit OFFSET :offset",
                p, (rs, i) -> view(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    /** One of my notifications; someone else's is 404 (no hint that it exists). */
    @Transactional(readOnly = true)
    public NotificationView get(Long id) {
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("me", CurrentUser.requireId());
        return jdbc.query(VIEW_COLUMNS + " WHERE n.id = :id AND n.user_id = :me AND n.cleared_at IS NULL", p, (rs, i) -> view(rs))
                .stream().findFirst().orElseThrow(() -> new NotFoundException("admin.notifications", id));
    }

    /** POST /notifications/read with {"ids": [..]} or {"ids": "all"}. Repeating it changes nothing. */
    @Transactional
    public UnreadCountResponse markRead(MarkReadRequest request) {
        JsonNode ids = request == null ? null : request.ids();
        if (ids == null || ids.isNull()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "ids is required: a list of ids or \"all\"");
        }
        MapSqlParameterSource p = new MapSqlParameterSource("me", CurrentUser.requireId());
        if (ids.isTextual() && "all".equalsIgnoreCase(ids.asText())) {
            jdbc.update("UPDATE admin.notifications SET read_at = now(), updated_at = now(), updated_by = :me, version = version + 1 "
                    + "WHERE user_id = :me AND read_at IS NULL", p);
            return unreadCount();
        }
        if (!ids.isArray()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "ids must be a list of ids or \"all\"");
        }
        List<Long> list = new ArrayList<>();
        for (JsonNode id : ids) {
            try {
                list.add(Long.parseLong(id.asText().trim()));
            } catch (NumberFormatException ex) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Not a notification id: " + id.asText());
            }
        }
        if (!list.isEmpty()) {
            p.addValue("ids", list);
            jdbc.update("UPDATE admin.notifications SET read_at = now(), updated_at = now(), updated_by = :me, version = version + 1 "
                    + "WHERE user_id = :me AND id IN (:ids) AND read_at IS NULL", p);
        }
        return unreadCount();
    }

    @Transactional
    public NotificationView markOneRead(Long id) {
        get(id);
        markRead(new MarkReadRequest(com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode().add(id)));
        return get(id);
    }

    /** "Clear all" in the bell: hides every notification of mine and marks it read. The rows stay (BR-09). */
    @Transactional
    public UnreadCountResponse clear() {
        jdbc.update("UPDATE admin.notifications SET cleared_at = now(), read_at = COALESCE(read_at, now()), updated_at = now(), "
                + "updated_by = :me, version = version + 1 WHERE user_id = :me AND cleared_at IS NULL",
                new MapSqlParameterSource("me", CurrentUser.requireId()));
        return unreadCount();
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount() {
        Long n = jdbc.queryForObject("SELECT count(*) FROM admin.notifications WHERE user_id = :me AND read_at IS NULL AND cleared_at IS NULL",
                new MapSqlParameterSource("me", CurrentUser.requireId()), Long.class);
        return new UnreadCountResponse(n == null ? 0 : n);
    }

    /**
     * FR-56.3: badges for the sidebar, keyed by menu id (frontend src/shared/config/navigation.ts). Only areas the
     * user may read, and only counts above zero.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> menuCounts() {
        Long me = CurrentUser.requireId();
        Map<String, Long> counts = new LinkedHashMap<>();
        if (can(Area.LICENCES_PERMITS, Action.READ)) {
            put(counts, "licence.expiry-alerts", "SELECT count(*) FROM licence.expiry_alerts WHERE acknowledged_by IS NULL", null);
        }
        if (can(Area.TREES_FELLING, Action.APPROVE)) {
            put(counts, "site.tree-approval", "SELECT count(*) FROM site.trees WHERE status = 'PENDING_APPROVAL'", null);
        }
        if (can(Area.TREES_FELLING, Action.READ)) {
            put(counts, "felling.offline-capture", "SELECT count(*) FROM felling.field_sync_entries "
                    + "WHERE user_id = :me AND status IN ('FAILED', 'CONFLICT', 'QUOTA_HOLD')", me);
        }
        if (can(Area.TRANSPORT, Action.READ)) {
            put(counts, "transport.reconciliation", "SELECT count(*) FROM transport.reconciliations WHERE status = 'FLAGGED'", null);
        }
        if (can(Area.INVENTORY, Action.READ)) {
            put(counts, "inventory.stock-take-alerts", "SELECT count(*) FROM inventory.stock_items "
                    + "WHERE min_threshold_m3 IS NOT NULL AND on_hand_m3 - reserved_m3 < min_threshold_m3", null);
        }
        if (can(Area.INVOICES_PAYMENTS, Action.APPROVE)) {
            put(counts, "sales.credit-control", "SELECT count(*) FROM sales.credit_overrides WHERE status = 'PENDING'", null);
        }
        return counts;
    }

    private void put(Map<String, Long> counts, String menuId, String sql, Long me) {
        Long n = jdbc.queryForObject(sql, new MapSqlParameterSource("me", me), Long.class);
        if (n != null && n > 0) {
            counts.put(menuId, n);
        }
    }

    private static boolean can(Area area, Action action) {
        String wanted = Permissions.authority(area, action);
        return CurrentUser.get().map(u -> u.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(wanted::equals))
                .orElse(false);
    }

    // ---- raising notifications (used by every module and job) ---------------------------------------------------

    /**
     * Notifies every active user whose role receives this event type (NotificationEvents). Returns how many users
     * got a notification. Call it inside your transaction: if your change rolls back, so do the notifications, and
     * e-mails go out only after the commit.
     */
    @Transactional
    public int notifyRoles(String eventId, String title, String message, String link, String sourceType, Long sourceId) {
        EventType event = NotificationEvents.require(eventId);
        List<Long> users = jdbc.queryForList("""
                SELECT DISTINCT u.id FROM auth.users u
                  JOIN auth.user_roles ur ON ur.user_id = u.id
                  JOIN auth.roles r ON r.id = ur.role_id
                 WHERE u.status = 'ACTIVE' AND r.active AND r.code IN (:roles)
                """, new MapSqlParameterSource("roles", event.roles()), Long.class);
        return deliver(event, users, title, message, link, sourceType, sourceId);
    }

    /** Notifies the given users (for example the person who requested an approval), whatever their role. */
    @Transactional
    public int notifyUsers(String eventId, Collection<Long> userIds, String title, String message, String link, String sourceType,
            Long sourceId) {
        EventType event = NotificationEvents.require(eventId);
        List<Long> active = userIds == null || userIds.isEmpty() ? List.of()
                : jdbc.queryForList("SELECT id FROM auth.users WHERE status = 'ACTIVE' AND id IN (:ids)",
                        new MapSqlParameterSource("ids", userIds), Long.class);
        return deliver(event, active, title, message, link, sourceType, sourceId);
    }

    private int deliver(EventType event, List<Long> users, String title, String message, String link, String sourceType, Long sourceId) {
        int created = 0;
        LocalTime now = ZonedDateTime.now(CompanyClock.ZONE).toLocalTime();
        for (Long userId : users) {
            Channels channels = channelsOf(userId, event);
            boolean inApp = channels.inApp() || event.critical();
            boolean email = channels.email() && (event.critical() || !inQuietHours(userId, now));
            if (!inApp && !email) {
                continue;
            }
            MapSqlParameterSource p = new MapSqlParameterSource()
                    .addValue("user", userId).addValue("type", event.id()).addValue("severity", event.level())
                    .addValue("module", event.module()).addValue("title", title).addValue("body", message).addValue("link", link)
                    .addValue("sourceType", sourceType).addValue("sourceId", sourceId)
                    .addValue("emailStatus", email ? "PENDING" : null).addValue("hidden", !inApp)
                    .addValue("by", CurrentUser.idOrNull());
            Long id = jdbc.queryForObject("""
                    INSERT INTO admin.notifications (user_id, type, event, severity, module, title, body, link, source_type, source_id,
                                                     email_status, read_at, cleared_at, created_by, updated_by)
                    VALUES (:user, :type, :type, :severity, :module, :title, :body, :link, :sourceType, :sourceId, :emailStatus,
                            CASE WHEN :hidden THEN now() END, CASE WHEN :hidden THEN now() END, :by, :by)
                    RETURNING id
                    """, p, Long.class);
            if (email) {
                String to = jdbc.queryForObject("SELECT email FROM auth.users WHERE id = :user", p, String.class);
                mailer.sendAfterCommit(id, to, title, message, link);
            }
            created++;
        }
        return created;
    }

    private record Channels(boolean inApp, boolean email) {
    }

    private Channels channelsOf(Long userId, EventType event) {
        List<Channels> saved = jdbc.query("SELECT in_app, email FROM admin.notification_preferences WHERE user_id = :u AND type = :t",
                new MapSqlParameterSource("u", userId).addValue("t", event.id()),
                (rs, i) -> new Channels(rs.getBoolean("in_app"), rs.getBoolean("email")));
        return saved.isEmpty() ? new Channels(event.inApp(), event.email()) : saved.get(0);
    }

    /** True when quiet hours are on for the user and the time is inside them (a range may pass midnight). */
    boolean inQuietHours(Long userId, LocalTime now) {
        List<LocalTime[]> rows = jdbc.query("SELECT start_time, end_time FROM admin.quiet_hours WHERE user_id = :u AND enabled",
                new MapSqlParameterSource("u", userId),
                (rs, i) -> new LocalTime[] {rs.getObject("start_time", LocalTime.class), rs.getObject("end_time", LocalTime.class)});
        if (rows.isEmpty() || rows.get(0)[0] == null || rows.get(0)[1] == null) {
            return false;
        }
        return isBetween(now, rows.get(0)[0], rows.get(0)[1]);
    }

    static boolean isBetween(LocalTime now, LocalTime from, LocalTime to) {
        if (from.equals(to)) {
            return false;
        }
        return from.isBefore(to) ? !now.isBefore(from) && now.isBefore(to) : !now.isBefore(from) || now.isBefore(to);
    }

    private static NotificationView view(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new NotificationView(
                String.valueOf(rs.getLong("id")),
                rs.getString("level") == null ? "info" : rs.getString("level"),
                rs.getString("module") == null ? "system" : rs.getString("module"),
                rs.getString("event"),
                rs.getString("title"),
                rs.getString("body"),
                created == null ? null : created.toInstant(),
                rs.getTimestamp("read_at") != null,
                rs.getString("link"),
                rs.getString("email_status"));
    }
}
