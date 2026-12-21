package lk.timbertrack.admin.fr03_audit_log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuditLogIntegrationTest extends ApiTestBase {

    private String code;
    private long entityId;
    private long actor;

    @BeforeEach
    void entries() {
        code = "FP-T" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        entityId = ThreadLocalRandom.current().nextLong(1_000_000, 9_000_000);
        actor = createUser("COMPLIANCE");
        insert("CREATE", null, "{\"permitNo\":\"" + code + "\",\"totalQuotaM3\":100,\"status\":\"DRAFT\",\"version\":0}", "2026-11-10T04:00:00Z");
        insert("UPDATE", "{\"permitNo\":\"" + code + "\",\"totalQuotaM3\":100,\"version\":0}",
            "{\"permitNo\":\"" + code + "\",\"totalQuotaM3\":120,\"version\":1}", "2026-11-11T04:00:00Z");
        insert("APPROVE", "{\"status\":\"PENDING\"}", "{\"status\":\"ACTIVE\",\"reason\":\"=checked by FD\"}", "2026-11-12T04:00:00Z");
    }

    private void insert(String action, String oldValue, String newValue, String at) {
        jdbc.update("""
                INSERT INTO admin.audit_log (at, user_id, ip, action, entity_type, entity_id, old_value, new_value, created_by)
                VALUES (CAST(? AS timestamptz), ?, CAST('10.0.0.5' AS inet), ?, 'licence.felling_permits', ?,
                        CAST(? AS jsonb), CAST(? AS jsonb), ?)
                """, at, actor, action, entityId, oldValue, newValue, actor);
    }

    @Test
    void listShowsTheFrontendShapeNewestFirst() throws Exception {
        signInAs("ADMIN");
        JsonNode page = body(call(getJson("/api/v1/audit-logs?recordId={c}&pageSize=10", code)).andExpect(status().isOk()));

        assertThat(page.get("totalItems").asLong()).isEqualTo(3);
        JsonNode approve = page.get("items").get(0);
        assertThat(approve.get("action").asText()).isEqualTo("APPROVE");
        assertThat(approve.get("module").asText()).isEqualTo("Permits");
        assertThat(approve.get("recordType").asText()).isEqualTo("Felling permit");
        assertThat(approve.get("recordId").asText()).isEqualTo(code); // taken from the earlier create/update rows
        assertThat(approve.get("userName").asText()).isEqualTo("Test COMPLIANCE");
        assertThat(approve.get("userRole").asText()).isEqualTo("Compliance officer");
        assertThat(approve.get("ipAddress").asText()).isEqualTo("10.0.0.5");
        assertThat(approve.get("reason").asText()).isEqualTo("=checked by FD");
        assertThat(approve.get("summary").asText()).contains("PENDING → ACTIVE");

        JsonNode update = page.get("items").get(1);
        assertThat(update.get("changes")).hasSize(1);
        assertThat(update.get("changes").get(0).get("field").asText()).isEqualTo("Total quota m3");
        assertThat(update.get("changes").get(0).get("oldValue").asText()).isEqualTo("100");
        assertThat(update.get("changes").get(0).get("newValue").asText()).isEqualTo("120");
        assertThat(page.get("items").get(2).get("changes")).isEmpty();
    }

    @Test
    void filtersCombineAndDatesAreColomboDays() throws Exception {
        signInAs("ADMIN");
        assertThat(total("recordId=" + code + "&action=UPDATE")).isEqualTo(1);
        assertThat(total("recordId=" + code + "&module=permits")).isEqualTo(3);
        assertThat(total("recordId=" + code + "&module=Sales")).isZero();
        assertThat(total("recordId=" + code + "&dateFrom=2026-11-11&dateTo=2026-11-11")).isEqualTo(1);
        assertThat(total("recordId=" + code + "&user=test compl")).isEqualTo(3);

        call(getJson("/api/v1/audit-logs?dateFrom=2026-11-12&dateTo=2026-11-01")).andExpect(status().isBadRequest());
    }

    @Test
    void summaryCountsEventsUsersUpdatesAndApprovals() throws Exception {
        signInAs("ADMIN");
        JsonNode s = body(call(getJson("/api/v1/audit-logs/summary?recordId={c}", code)).andExpect(status().isOk()));
        assertThat(s.get("events").asLong()).isEqualTo(3);
        assertThat(s.get("users").asLong()).isEqualTo(1);
        assertThat(s.get("updates").asLong()).isEqualTo(1);
        assertThat(s.get("approvals").asLong()).isEqualTo(1);
    }

    @Test
    void exportIsCsvWithBomEscapedFormulasAndIsAudited() throws Exception {
        signInAs("ADMIN");
        byte[] bytes = call(get("/api/v1/audit-logs/export?recordId={c}", code))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
            .andReturn().getResponse().getContentAsByteArray();
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertThat(csv).startsWith("\uFEFFTimestamp (UTC),User,Role");
        assertThat(csv.split("\r\n")).hasSize(4);
        assertThat(csv).contains("'=checked by FD");
        Integer exports = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE action = 'EXPORT' AND new_value->>'rows' = '3'",
            Integer.class);
        assertThat(exports).isPositive();
    }

    @Test
    void entriesCannotBeWrittenAndNeedPermission() throws Exception {
        signInAs("ADMIN");
        call(postJson("/api/v1/audit-logs", "{}")).andExpect(status().is4xxClientError());

        signInAs("FIELD_TEAM");
        call(getJson("/api/v1/audit-logs")).andExpect(status().isForbidden());
    }

    // ---- edge cases added for FR-03.2, FR-03.3, FR-03.4 and FR-03.5 ----

    private long firstEntryId() {
        Long id = jdbc.queryForObject("SELECT min(id) FROM admin.audit_log WHERE entity_id = ?", Long.class, entityId);
        assertThat(id).isNotNull();
        return id;
    }

    @Test
    void getOneEntryAndUnknownIdIsNotFound() throws Exception {
        long id = firstEntryId();
        signInAs("ADMIN");
        JsonNode entry = body(call(getJson("/api/v1/audit-logs/{id}", id)).andExpect(status().isOk()));
        assertThat(entry.get("id").asLong()).isEqualTo(id);
        assertThat(entry.get("recordId").asText()).isEqualTo(code);
        call(getJson("/api/v1/audit-logs/{id}", 999_999_999L)).andExpect(status().isNotFound());
    }

    @Test
    void pageSizeIsCappedAtOneHundred() throws Exception {
        signInAs("ADMIN");
        JsonNode page = body(call(getJson("/api/v1/audit-logs?pageSize=500")).andExpect(status().isOk()));
        assertThat(page.get("pageSize").asInt()).isEqualTo(100);
    }

    @Test
    void summaryAndExportNeedPermission() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson("/api/v1/audit-logs/summary")).andExpect(status().isForbidden());
        call(get("/api/v1/audit-logs/export")).andExpect(status().isForbidden());
    }

    @Test
    void deleteIsNeverAllowed() throws Exception {
        long id = firstEntryId();
        signInAs("ADMIN");
        call(delete("/api/v1/audit-logs/{id}", id).with(csrf())).andExpect(status().isMethodNotAllowed());
    }

    private long total(String query) throws Exception {
        return body(call(getJson("/api/v1/audit-logs?" + query)).andExpect(status().isOk())).get("totalItems").asLong();
    }
}
