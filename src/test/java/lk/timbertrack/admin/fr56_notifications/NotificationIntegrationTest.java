package lk.timbertrack.admin.fr56_notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class NotificationIntegrationTest extends ApiTestBase {

    @Autowired
    NotificationService notifications;

    private String uniqueTitle() {
        return "Permit FP-" + UUID.randomUUID().toString().substring(0, 6) + " expires in 7 days";
    }

    @Test
    void eventsReachOnlyTheirRolesAndOnlyTheOwnerCanReadThem() throws Exception {
        long compliance = createUser("COMPLIANCE");
        long sales = createUser("SALES");
        String title = uniqueTitle();
        notifications.notifyRoles("permit-expiry", title, "Renew it before it expires.", "/licence-permit/expiry-alerts",
                "licence.felling_permits", 1L);

        signInAsUser(compliance);
        JsonNode page = body(call(getJson("/api/v1/notifications?unread=true")).andExpect(status().isOk()));
        JsonNode mine = find(page, title);
        assertThat(mine.get("level").asText()).isEqualTo("warn");
        assertThat(mine.get("module").asText()).isEqualTo("licence");
        assertThat(mine.get("event").asText()).isEqualTo("permit-expiry");
        assertThat(mine.get("read").asBoolean()).isFalse();
        assertThat(mine.get("href").asText()).isEqualTo("/licence-permit/expiry-alerts");
        String id = mine.get("id").asText();
        long unread = body(call(getJson("/api/v1/notifications/unread-count"))).get("count").asLong();
        assertThat(unread).isPositive();

        // E-mail is on by default for this event: it goes out after the commit and the status is recorded.
        await().atMost(Duration.ofSeconds(5)).until(() -> "SENT".equals(
                jdbc.queryForObject("SELECT email_status FROM admin.notifications WHERE id = ?", String.class, Long.parseLong(id))));

        signInAsUser(sales);
        assertThat(find(body(call(getJson("/api/v1/notifications"))), title)).isNull();
        call(getJson("/api/v1/notifications/{id}", id)).andExpect(status().isNotFound());
        call(postJson("/api/v1/notifications/read", Map.of("ids", List.of(id)))).andExpect(status().isOk());

        signInAsUser(compliance);
        assertThat(body(call(getJson("/api/v1/notifications/{id}", id))).get("read").asBoolean()).isFalse();
        JsonNode after = body(call(postJson("/api/v1/notifications/read", Map.of("ids", List.of(id)))).andExpect(status().isOk()));
        assertThat(after.get("count").asLong()).isEqualTo(unread - 1);
        assertThat(body(call(getJson("/api/v1/notifications/{id}", id))).get("read").asBoolean()).isTrue();

        call(postJson("/api/v1/notifications/read", Map.of("ids", "all"))).andExpect(status().isOk());
        assertThat(body(call(getJson("/api/v1/notifications/unread-count"))).get("count").asLong()).isZero();
        call(postJson("/api/v1/notifications/clear", null)).andExpect(status().isOk());
        assertThat(body(call(getJson("/api/v1/notifications"))).get("totalItems").asLong()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM admin.notifications WHERE id = ?", Integer.class, Long.parseLong(id)))
                .isEqualTo(1); // cleared, never deleted (BR-09)
    }

    @Test
    void preferencesSwitchChannelsOffButCriticalStaysInTheApp() throws Exception {
        long me = signInAs("FORESTRY_SUPERVISOR");
        JsonNode prefs = body(call(getJson("/api/v1/notifications/preferences/me")).andExpect(status().isOk()));
        assertThat(prefs.get("events").get("approval-waiting").get("inApp").asBoolean()).isTrue();
        assertThat(prefs.get("quietHours").get("enabled").asBoolean()).isFalse();

        Map<String, Object> off = Map.of("inApp", false, "email", false, "sms", false);
        Map<String, Object> body = Map.of("events", Map.of("approval-waiting", off, "felling-blocked", off),
                "quietHours", Map.of("enabled", true, "from", "21:30", "to", "06:00"));
        JsonNode saved = body(call(putJson("/api/v1/notifications/preferences/me", body)).andExpect(status().isOk()));
        assertThat(saved.get("events").get("approval-waiting").get("inApp").asBoolean()).isFalse();
        assertThat(saved.get("events").get("felling-blocked").get("inApp").asBoolean()).isTrue(); // critical
        assertThat(saved.get("quietHours").get("from").asText()).isEqualTo("21:30");

        String quiet = uniqueTitle();
        String loud = uniqueTitle();
        notifications.notifyUsers("approval-waiting", List.of(me), quiet, "x", null, null, null);
        notifications.notifyUsers("felling-blocked", List.of(me), loud, "x", null, null, null);
        JsonNode page = body(call(getJson("/api/v1/notifications")));
        assertThat(find(page, quiet)).isNull();
        assertThat(find(page, loud).get("level").asText()).isEqualTo("critical");

        Map<String, Object> same = Map.of("events", Map.of(), "quietHours", Map.of("enabled", true, "from", "06:00", "to", "06:00"));
        call(putJson("/api/v1/notifications/preferences/me", same)).andExpect(status().isBadRequest());
        Map<String, Object> unknown = Map.of("events", Map.of("nope", off), "quietHours", Map.of("enabled", false, "from", "22:00", "to", "06:00"));
        call(putJson("/api/v1/notifications/preferences/me", unknown)).andExpect(status().isBadRequest());
        Map<String, Object> badTime = Map.of("events", Map.of(), "quietHours", Map.of("enabled", true, "from", "25:00", "to", "06:00"));
        call(putJson("/api/v1/notifications/preferences/me", badTime)).andExpect(status().isBadRequest());
    }

    @Test
    void menuCountsShowOnlyAreasTheUserMayRead() throws Exception {
        long field = signInAs("FIELD_TEAM");
        jdbc.update("INSERT INTO felling.field_sync_entries (client_uuid, entity_type, payload, status, user_id) "
                + "VALUES (?, 'FELLING_LOG', '{}'::jsonb, 'FAILED', ?)", UUID.randomUUID(), field);
        JsonNode counts = body(call(getJson("/api/v1/notifications/menu-counts")).andExpect(status().isOk()));
        assertThat(counts.get("felling.offline-capture").asLong()).isEqualTo(1);
        assertThat(counts.has("sales.credit-control")).isFalse();
        assertThat(counts.has("site.tree-approval")).isFalse(); // field team cannot approve trees
    }

    private static JsonNode find(JsonNode page, String title) {
        for (JsonNode n : page.get("items")) {
            if (title.equals(n.get("title").asText())) {
                return n;
            }
        }
        return null;
    }
}
