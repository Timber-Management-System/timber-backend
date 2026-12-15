package lk.timbertrack.licence.fr06_quota_tracking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuotaTrackingIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/licence-permit/quota";

    private long permitId;
    private String teak;
    private String hora;

    @BeforeEach
    void permit() {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        Long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-Q" + tag, today.minusYears(1), today.plusYears(1));
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "Q-" + tag, "Kegalle " + tag);
        teak = "Teak " + tag;
        hora = "Hora " + tag;
        Long teakId = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "QT" + tag, teak);
        Long horaId = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "QH" + tag, hora);
        permitId = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 50, 'SMALIAN') RETURNING id
                """, Long.class, "FP-Q" + tag, licence, site, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 30), (?, ?, 20)",
                permitId, teakId, permitId, horaId);
    }

    private Map<String, Object> entry(String species, Object volume, long version) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitId", String.valueOf(permitId));
        m.put("fellingDate", CompanyClock.today().toString());
        m.put("species", species);
        m.put("logCount", 3);
        m.put("volumeM3", volume);
        m.put("expectedPermitVersion", version);
        return m;
    }

    private long version() throws Exception {
        return body(call(getJson(BASE + "/permits/{id}", permitId)).andExpect(status().isOk())).get("version").asLong();
    }

    @Test
    void recordsOnceAndRefusesStaleOrOverQuota() throws Exception {
        signInAs("FORESTRY_SUPERVISOR");
        JsonNode list = body(call(getJson(BASE + "/permits?pageSize=100")).andExpect(status().isOk()));
        assertThat(list.get("items").findValuesAsText("id")).contains(String.valueOf(permitId));

        long v0 = version();
        String key = UUID.randomUUID().toString();
        JsonNode first = body(call(postJson(BASE + "/felling-entries", entry(teak, 12.5, v0)).header("Idempotency-Key", key))
                .andExpect(status().isCreated()));
        assertThat(first.get("entry").get("status").asText()).isEqualTo("APPROVED");
        assertThat(first.get("entry").get("reference").asText()).startsWith("FEL-");
        assertThat(first.get("entry").get("remainingAfterM3").decimalValue()).isEqualByComparingTo("37.5");
        assertThat(first.get("permit").get("usedM3").decimalValue()).isEqualByComparingTo("12.5");
        assertThat(first.get("permit").get("version").asLong()).isGreaterThan(v0);
        JsonNode replay = body(call(postJson(BASE + "/felling-entries", entry(teak, 12.5, v0)).header("Idempotency-Key", key))
                .andExpect(status().isCreated()));
        assertThat(replay.get("entry").get("id").asText()).isEqualTo(first.get("entry").get("id").asText());

        // The user was looking at the old version.
        call(postJson(BASE + "/felling-entries", entry(teak, 1, v0)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("QUOTA_CHANGED"))
                .andExpect(jsonPath("$.details.availableM3").value(37.5));

        // Teak has 30 - 12.5 = 17.5 left: 20 is refused and kept as a BLOCKED entry.
        long v1 = version();
        call(postJson(BASE + "/felling-entries", entry(teak, 20, v1)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("QUOTA_EXCEEDED"))
                .andExpect(jsonPath("$.details.availableM3").value(17.5)).andExpect(jsonPath("$.details.requestedM3").value(20));
        JsonNode blocked = body(call(getJson(BASE + "/felling-entries?status=BLOCKED&permitId={id}", permitId)).andExpect(status().isOk()));
        assertThat(blocked.get("totalItems").asLong()).isEqualTo(1);
        assertThat(blocked.get("items").get(0).get("blockedCode").asText()).isEqualTo("QUOTA_EXCEEDED");
        assertThat(version()).isEqualTo(v1);
        assertThat(body(call(getJson(BASE + "/permits/{id}", permitId))).get("usedM3").decimalValue()).isEqualByComparingTo("12.5");

        JsonNode second = body(call(postJson(BASE + "/felling-entries", entry(hora, 20, v1))).andExpect(status().isCreated()));
        assertThat(second.get("permit").get("remainingM3").decimalValue()).isEqualByComparingTo("17.5");
        JsonNode all = body(call(getJson(BASE + "/permits/{id}/felling-entries", permitId)).andExpect(status().isOk()));
        assertThat(all.get("totalItems").asLong()).isEqualTo(3);
        assertThat(all.get("items").get(0).get("species").asText()).isEqualTo(hora);

        call(postJson(BASE + "/felling-entries", entry(hora, 1, version())))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("QUOTA_EXHAUSTED"));
        Integer blockedAudits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE action = 'BLOCK' AND entity_type = 'licence.felling_entries'"
                + " AND entity_id IN (SELECT id FROM licence.felling_entries WHERE permit_id = ?)", Integer.class, permitId);
        assertThat(blockedAudits).isEqualTo(2);
    }

    @Test
    void refusesInactivePermitsAndBadInput() throws Exception {
        signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> unknownSpecies = entry("Ebony", 1, version());
        call(postJson(BASE + "/felling-entries", unknownSpecies))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        Map<String, Object> future = entry(teak, 1, version());
        future.put("fellingDate", CompanyClock.today().plusDays(1).toString());
        call(postJson(BASE + "/felling-entries", future))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        Map<String, Object> noLogs = entry(teak, 1, version());
        noLogs.put("logCount", 0);
        call(postJson(BASE + "/felling-entries", noLogs))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        jdbc.update("UPDATE licence.felling_permits SET status = 'SUSPENDED' WHERE id = ?", permitId);
        call(postJson(BASE + "/felling-entries", entry(teak, 1, version())))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("PERMIT_NOT_ACTIVE"));

        signInAs("AUDITOR");
        call(postJson(BASE + "/felling-entries", entry(teak, 1, version()))).andExpect(status().isForbidden());
    }
}
