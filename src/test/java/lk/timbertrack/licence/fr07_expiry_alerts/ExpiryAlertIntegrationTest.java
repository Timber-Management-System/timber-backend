package lk.timbertrack.licence.fr07_expiry_alerts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr07_expiry_alerts.service.ExpiryAlertService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ExpiryAlertIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/licence-permit/expiry";

    @Autowired
    ExpiryAlertService alerts;

    private long licence(String no, LocalDate expires, String status) {
        return jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'SAWMILL', 'Forest Department', ?, ?, ?) RETURNING id
                """, Long.class, no, expires.minusYears(1), expires, status);
    }

    private List<JsonNode> alertsFor(String reference) throws Exception {
        JsonNode page = body(call(getJson(BASE + "/alerts?pageSize=100")).andExpect(status().isOk()));
        List<JsonNode> out = new ArrayList<>();
        page.get("items").forEach(a -> {
            if (reference.equals(a.get("documentRef").asText())) {
                out.add(a);
            }
        });
        return out;
    }

    @Test
    void bandsAreRaisedOnceAndAcknowledgedOnce() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        String soon = "LIC-X7" + tag;
        String month = "LIC-X30" + tag;
        String gone = "LIC-XE" + tag;
        String quiet = "LIC-XQ" + tag;
        String inactive = "LIC-XI" + tag;
        licence(soon, today, "ACTIVE");                   // valid through today: the 7-day band
        licence(month, today.plusDays(30), "ACTIVE");     // 30-day band
        licence(gone, today.minusDays(2), "ACTIVE");      // expired
        licence(quiet, today.plusDays(31), "ACTIVE");     // no alert yet
        licence(inactive, today.plusDays(3), "SUSPENDED"); // never alerted on

        assertThat(alerts.generate(today)).isGreaterThanOrEqualTo(3);
        assertThat(alerts.generate(today)).isZero(); // safe to re-run

        signInAs("COMPLIANCE");
        JsonNode seven = alertsFor(soon).get(0);
        assertThat(seven.get("threshold").asInt()).isEqualTo(7);
        assertThat(seven.get("severity").asText()).isEqualTo("critical");
        assertThat(seven.get("daysRemainingAtGeneration").asInt()).isZero();
        assertThat(seven.get("notificationStatus").asText()).isEqualTo("SENT");
        assertThat(seven.get("acknowledgedAt").isNull()).isTrue();
        assertThat(alertsFor(month).get(0).get("severity").asText()).isEqualTo("notice");
        assertThat(alertsFor(gone).get(0).get("threshold").asText()).isEqualTo("EXPIRED");
        assertThat(alertsFor(quiet)).isEmpty();
        assertThat(alertsFor(inactive)).isEmpty();

        // A later day moves the 30-day licence into the 14-day band: a second alert, the first one stays.
        assertThat(alerts.generate(today.plusDays(16))).isGreaterThanOrEqualTo(1);
        assertThat(alertsFor(month)).hasSize(2);

        String id = seven.get("id").asText();
        JsonNode acknowledged = body(call(postJson(BASE + "/alerts/{id}/acknowledge", null, id)).andExpect(status().isOk()));
        assertThat(acknowledged.get("acknowledgedBy").asText()).startsWith("Test");
        String at = acknowledged.get("acknowledgedAt").asText();
        signInAs("COMPLIANCE");
        JsonNode again = body(call(postJson(BASE + "/alerts/{id}/acknowledge", null, id)).andExpect(status().isOk()));
        assertThat(again.get("acknowledgedAt").asText()).isEqualTo(at);

        JsonNode documents = body(call(getJson(BASE + "/documents")).andExpect(status().isOk()));
        JsonNode doc = null;
        for (JsonNode d : documents) {
            if (inactive.equals(d.get("reference").asText())) {
                doc = d;
            }
        }
        assertThat(doc).isNotNull();
        assertThat(doc.get("status").asText()).isEqualTo("INACTIVE");
        assertThat(doc.get("kind").asText()).isEqualTo("COMPANY_LICENCE");

        call(postJson(BASE + "/alerts/999999999/acknowledge", null)).andExpect(status().isNotFound());
        signInAs("AUDITOR");
        call(postJson(BASE + "/alerts/{id}/acknowledge", null, id)).andExpect(status().isForbidden());
    }
}
