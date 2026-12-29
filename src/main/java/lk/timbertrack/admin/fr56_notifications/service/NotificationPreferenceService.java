package lk.timbertrack.admin.fr56_notifications.service;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferencesView;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferencesView.ChannelChoice;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferencesView.QuietHoursView;
import lk.timbertrack.admin.fr56_notifications.service.NotificationEvents.EventType;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-56.4: the signed-in user's channels per event type and quiet hours. Events without a saved row use the
 * event's defaults; critical events always stay in the app.
 */
@Service
public class NotificationPreferenceService {

    private static final QuietHoursView DEFAULT_QUIET = new QuietHoursView(false, "22:00", "06:00");

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;

    public NotificationPreferenceService(NamedParameterJdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public NotificationPreferencesView mine() {
        Long me = CurrentUser.requireId();
        Map<String, ChannelChoice> events = new LinkedHashMap<>();
        for (EventType e : NotificationEvents.ALL) {
            events.put(e.id(), new ChannelChoice(e.inApp(), e.email(), e.sms()));
        }
        MapSqlParameterSource p = new MapSqlParameterSource("me", me);
        jdbc.query("SELECT type, in_app, email, sms FROM admin.notification_preferences WHERE user_id = :me", p, rs -> {
            String type = rs.getString("type");
            if (events.containsKey(type)) {
                boolean critical = NotificationEvents.require(type).critical();
                events.put(type, new ChannelChoice(rs.getBoolean("in_app") || critical, rs.getBoolean("email"), rs.getBoolean("sms")));
            }
        });
        List<QuietHoursView> quiet = jdbc.query("SELECT enabled, start_time, end_time FROM admin.quiet_hours WHERE user_id = :me", p,
                (rs, i) -> new QuietHoursView(rs.getBoolean("enabled"), hhmm(rs.getObject("start_time", LocalTime.class), "22:00"),
                        hhmm(rs.getObject("end_time", LocalTime.class), "06:00")));
        return new NotificationPreferencesView(events, quiet.isEmpty() ? DEFAULT_QUIET : quiet.get(0));
    }

    /** Saves every event choice and the quiet hours. Unknown events are refused; from = to is refused. */
    @Transactional
    public NotificationPreferencesView saveMine(NotificationPreferencesView prefs) {
        Long me = CurrentUser.requireId();
        QuietHoursView q = prefs.quietHours();
        if (q.from().equals(q.to())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Quiet hours must start and end at different times");
        }
        NotificationPreferencesView before = mine();
        for (Map.Entry<String, ChannelChoice> entry : prefs.events().entrySet()) {
            EventType event = NotificationEvents.find(entry.getKey()).orElseThrow(() -> new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED, "Unknown notification event: " + entry.getKey()));
            ChannelChoice c = entry.getValue();
            jdbc.update("""
                    INSERT INTO admin.notification_preferences (user_id, type, in_app, email, sms, created_by, updated_by)
                    VALUES (:me, :type, :inApp, :email, :sms, :me, :me)
                    ON CONFLICT (user_id, type) DO UPDATE
                       SET in_app = EXCLUDED.in_app, email = EXCLUDED.email, sms = EXCLUDED.sms, updated_at = now(),
                           updated_by = EXCLUDED.updated_by, version = admin.notification_preferences.version + 1
                    """, new MapSqlParameterSource("me", me).addValue("type", event.id())
                    .addValue("inApp", c.inApp() || event.critical()).addValue("email", c.email()).addValue("sms", c.sms()));
        }
        jdbc.update("""
                INSERT INTO admin.quiet_hours (user_id, start_time, end_time, enabled, created_by, updated_by)
                VALUES (:me, CAST(:from AS time), CAST(:to AS time), :enabled, :me, :me)
                ON CONFLICT (user_id) DO UPDATE
                   SET start_time = EXCLUDED.start_time, end_time = EXCLUDED.end_time, enabled = EXCLUDED.enabled,
                       updated_at = now(), updated_by = EXCLUDED.updated_by, version = admin.quiet_hours.version + 1
                """, new MapSqlParameterSource("me", me).addValue("from", q.from()).addValue("to", q.to()).addValue("enabled", q.enabled()));
        NotificationPreferencesView after = mine();
        audit.record("UPDATE", "admin.notification_preferences", me, before, after);
        return after;
    }

    private static String hhmm(LocalTime t, String fallback) {
        return t == null ? fallback : String.format("%02d:%02d", t.getHour(), t.getMinute());
    }
}
