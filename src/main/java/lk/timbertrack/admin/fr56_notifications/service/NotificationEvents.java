package lk.timbertrack.admin.fr56_notifications.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The FR-56 event types: who receives each one and the default channels. Same list as the frontend
 * (src/modules/audit-admin/fr-56-notifications/schemas/notification.schema.ts); keep both in step.
 * Critical events are always shown in the app and ignore quiet hours (FR-56.4).
 */
public final class NotificationEvents {

    /** One event type. module is the frontend filter value; level is critical, warn, ok or info. */
    public record EventType(String id, String module, String level, boolean inApp, boolean email, boolean sms, Set<String> roles) {

        public boolean critical() {
            return "critical".equals(level);
        }
    }

    private static final Set<String> BOSSES = Set.of("ADMIN", "OWNER", "MANAGEMENT");

    private static Set<String> with(Set<String> base, String... more) {
        return Stream.concat(base.stream(), Stream.of(more)).collect(Collectors.toUnmodifiableSet());
    }

    private static final Set<String> PERMIT = with(BOSSES, "COMPLIANCE", "FORESTRY_SUPERVISOR", "AUDITOR");
    private static final Set<String> FELLING = with(BOSSES, "COMPLIANCE", "FORESTRY_SUPERVISOR", "FIELD_TEAM");
    private static final Set<String> APPROVAL = with(BOSSES, "COMPLIANCE", "FORESTRY_SUPERVISOR");
    private static final Set<String> FIELD = Set.of("FORESTRY_SUPERVISOR", "FIELD_TEAM");
    private static final Set<String> TRANSPORT = with(BOSSES, "TRANSPORT", "SAWMILL_MANAGER", "YARD_MANAGER", "AUDITOR");
    private static final Set<String> STOCK = with(BOSSES, "YARD_MANAGER", "SAWMILL_MANAGER", "PURCHASING");
    private static final Set<String> CREDIT = with(BOSSES, "SALES", "ACCOUNTANT");
    private static final Set<String> DISPATCH = with(BOSSES, "SALES", "TRANSPORT", "YARD_MANAGER");
    private static final Set<String> SYNC = Set.of("ADMIN", "FORESTRY_SUPERVISOR", "FIELD_TEAM");
    private static final Set<String> SAFETY = with(BOSSES, "FORESTRY_SUPERVISOR");
    private static final Set<String> SYSTEM = Set.of("ADMIN");
    private static final Set<String> FLEET = with(BOSSES, "TRANSPORT");

    public static final List<EventType> ALL = List.of(
            new EventType("permit-expiry", "licence", "warn", true, true, false, PERMIT),
            new EventType("quota-used", "licence", "warn", true, true, false, PERMIT),
            new EventType("felling-blocked", "site", "critical", true, true, true, FELLING),
            new EventType("approval-waiting", "site", "info", true, true, false, APPROVAL),
            new EventType("entry-deadline", "site", "warn", true, false, false, FIELD),
            new EventType("logs-missing", "transport", "critical", true, true, true, TRANSPORT),
            new EventType("low-stock", "inventory", "warn", true, true, false, STOCK),
            new EventType("credit-limit", "sales", "warn", true, true, false, CREDIT),
            new EventType("order-dispatch", "sales", "ok", true, false, false, DISPATCH),
            new EventType("sync-failed", "system", "warn", true, false, false, SYNC),
            // Backend events the frontend list does not have yet (they use their defaults).
            new EventType("safety-incident", "site", "critical", true, true, true, SAFETY),
            new EventType("fleet-expiry", "transport", "warn", true, true, false, FLEET),
            new EventType("job-failed", "system", "critical", true, true, false, SYSTEM));

    private static final Map<String, EventType> BY_ID = ALL.stream().collect(Collectors.toUnmodifiableMap(EventType::id, Function.identity()));

    private NotificationEvents() {
    }

    public static Optional<EventType> find(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static EventType require(String id) {
        return find(id).orElseThrow(() -> new IllegalArgumentException("Unknown notification event: " + id));
    }
}
