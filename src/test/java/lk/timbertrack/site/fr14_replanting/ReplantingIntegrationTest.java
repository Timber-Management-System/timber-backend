package lk.timbertrack.site.fr14_replanting;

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

class ReplantingIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/site-tree/replanting";

    private String tag;
    private String teak;
    private String teamCode;
    private String supervisor;
    private long lotId;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        teak = "Teak " + tag;
        teamCode = "TEAM-" + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false)", "TK" + tag, teak);
        long supervisorId = signInAs("FORESTRY_SUPERVISOR");
        supervisor = jdbc.queryForObject("SELECT full_name FROM auth.users WHERE id = ?", String.class, supervisorId);
        jdbc.update("INSERT INTO felling.teams (team_code, name, leader_user_id) VALUES (?, ?, ?)", teamCode, "Replanting team " + tag, supervisorId);
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", "Kalutara Ridge " + tag);
        lot.put("lotNumber", "Lot 1");
        lot.put("district", "Kalutara");
        lot.put("owner", "Lanka Estates");
        lot.put("ownershipType", "LEASED");
        lot.put("area", 6.8);
        lot.put("latitude", 6.7156);
        lot.put("longitude", 80.0624);
        lotId = body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> job(LocalDate date, String status, int count, Integer surviving, LocalDate checked, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("plantingDate", date.toString());
        m.put("siteLotId", lotId);
        m.put("species", teak);
        m.put("treeCount", count);
        m.put("survivingCount", surviving);
        m.put("lastCheckDate", checked == null ? null : checked.toString());
        m.put("teamId", teamCode);
        m.put("supervisor", supervisor);
        m.put("notes", "Along the stream");
        m.put("status", status);
        m.put("reason", reason);
        return m;
    }

    @Test
    void planCompleteCheckAndCancel() throws Exception {
        LocalDate today = CompanyClock.today();
        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("teams").findValuesAsText("id")).contains(teamCode);
        assertThat(options.get("supervisors").toString()).contains(supervisor);
        assertThat(options.get("lots").findValuesAsText("id")).contains(String.valueOf(lotId));

        // Planned jobs can't be in the past; done work can't be in the future.
        call(postJson(BASE, job(today.minusDays(1), "PLANNED", 200, null, null, null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("plantingDate"));
        call(postJson(BASE, job(today.plusDays(1), "COMPLETED", 200, null, null, null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        call(postJson(BASE, job(today.plusDays(3), "PLANNED", 0, null, null, null))).andExpect(status().isBadRequest());
        Map<String, Object> badTeam = job(today.plusDays(3), "PLANNED", 200, null, null, null);
        badTeam.put("teamId", "NO-SUCH-TEAM");
        call(postJson(BASE, badTeam)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_TEAM"));

        JsonNode planned = body(call(postJson(BASE, job(today.plusDays(3), "PLANNED", 200, null, null, null))).andExpect(status().isCreated()));
        long id = planned.get("id").asLong();
        assertThat(planned.get("recordId").asText()).startsWith("RP-");
        assertThat(planned.get("teamName").asText()).isEqualTo("Replanting team " + tag);
        assertThat(planned.get("survivingCount").isNull()).isTrue();
        assertThat(planned.get("history").get(0).get("action").asText()).isEqualTo("CREATED");

        // Survival is only for completed jobs, never more than planted, and needs a check date.
        call(putJson(BASE + "/{id}", job(today.minusDays(30), "COMPLETED", 200, 180, today, "short"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(putJson(BASE + "/{id}", withVersion(job(today.minusDays(30), "IN_PROGRESS", 200, 180, today, "Planting started early"), planned.get("version").asLong()), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("survivingCount"));
        call(putJson(BASE + "/{id}", withVersion(job(today.minusDays(30), "COMPLETED", 200, 210, today, "First survival check done"), planned.get("version").asLong()), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("survivingCount"));
        call(putJson(BASE + "/{id}", withVersion(job(today.minusDays(30), "COMPLETED", 200, 180, today.minusDays(31), "First survival check done"), planned.get("version").asLong()), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("lastCheckDate"));

        Map<String, Object> done = job(today.minusDays(30), "COMPLETED", 200, 180, today, "First survival check done");
        done.put("version", planned.get("version").asLong());
        JsonNode completed = body(call(putJson(BASE + "/{id}", done, id)).andExpect(status().isOk()));
        assertThat(completed.get("survivalPct").decimalValue()).isEqualByComparingTo("90");
        assertThat(completed.get("history").get(1).get("note").asText()).isEqualTo("First survival check done");
        call(putJson(BASE + "/{id}", done, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        call(postJson(BASE + "/{id}/cancel", Map.of("reason", "Seedlings did not arrive"), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COMPLETED"));

        // A planned job that will not happen is cancelled, then frozen.
        long other = body(call(postJson(BASE, job(today.plusDays(7), "PLANNED", 50, null, null, null))).andExpect(status().isCreated()))
                .get("id").asLong();
        call(postJson(BASE + "/{id}/cancel", Map.of("reason", "short"), other)).andExpect(status().isUnprocessableEntity());
        JsonNode cancelled = body(call(postJson(BASE + "/{id}/cancel", Map.of("reason", "Seedlings did not arrive"), other))
                .andExpect(status().isOk()));
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("cancelReason").asText()).isEqualTo("Seedlings did not arrive");
        call(putJson(BASE + "/{id}", job(today.plusDays(8), "PLANNED", 50, null, null, "Moved to next week"), other))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CANCELLED"));

        // Filters.
        assertThat(body(call(getJson(BASE + "?siteLotId={lot}", lotId))).get("totalItems").asInt()).isEqualTo(2);
        assertThat(body(call(getJson(BASE + "?siteLotId={lot}&status=CANCELLED", lotId))).get("totalItems").asInt()).isEqualTo(1);
        assertThat(body(call(getJson(BASE + "?siteLotId={lot}&from={f}", lotId, today.toString()))).get("totalItems").asInt()).isEqualTo(1);

        // Field teams record jobs; nobody deletes them (no DELETE endpoint, BR-09).
        signInAs("FIELD_TEAM");
        call(postJson(BASE, job(today.plusDays(10), "PLANNED", 20, null, null, null))).andExpect(status().isCreated());
    }

    private Map<String, Object> withVersion(Map<String, Object> input, long version) {
        input.put("version", version);
        return input;
    }

    @Test
    void rejectsMissingVersionWithoutChangingRecord() throws Exception {
        LocalDate today = CompanyClock.today();
        JsonNode created = body(call(postJson(BASE, job(today, "PLANNED", 100, null, null, null)))
                .andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        Map<String, Object> update = job(today, "PLANNED", 120, null, null, "Correct seedling count");
        call(putJson(BASE + "/{id}", update, id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.details.field").value("version"));
        call(getJson(BASE + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.treeCount").value(100))
                .andExpect(jsonPath("$.version").value(created.get("version").asInt()))
                .andExpect(jsonPath("$.history.length()").value(1));
        call(putJson(BASE + "/{id}", withVersion(update, created.get("version").asLong()), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.treeCount").value(120))
                .andExpect(jsonPath("$.version").value(created.get("version").asInt() + 1));
    }

    @Test
    void requiresConsistentSurvivalCheck() throws Exception {
        LocalDate today = CompanyClock.today();
        LocalDate planted = today.minusDays(1);
        call(postJson(BASE, job(planted, "IN_PROGRESS", 100, null, today, null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("lastCheckDate"));
        call(postJson(BASE, job(planted, "COMPLETED", 100, null, today, null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("survivingCount"));
        call(postJson(BASE, job(planted, "COMPLETED", 100, 80, null, null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("lastCheckDate"));
        JsonNode created = body(call(postJson(BASE, job(planted, "COMPLETED", 100, null, null, null)))
                .andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        long version = created.get("version").asLong();
        call(putJson(BASE + "/{id}", withVersion(job(planted, "COMPLETED", 100, null, today, "Record survival check"), version), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details.field").value("survivingCount"));
        JsonNode checked = body(call(putJson(BASE + "/{id}",
                withVersion(job(planted, "COMPLETED", 100, 0, today, "Record survival check"), version), id))
                .andExpect(status().isOk()));
        assertThat(checked.get("survivalPct").decimalValue()).isEqualByComparingTo("0");
    }
}
