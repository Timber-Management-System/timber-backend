package lk.timbertrack.felling.fr17_log_tags;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-17 log tags as the page uses them: tag the logs of a felled tree (BR-03), print, correct and void. */
class LogTagPageIntegrationTest extends ApiTestBase {

    private String tag;
    private String felledId;
    private String permitNo;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-17" + tag, today.minusYears(1), today.plusYears(1));
        long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "S17-" + tag,
                "Knuckles " + tag);
        long lot = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'L2') RETURNING id", Long.class, site);
        long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class,
                "S17" + tag, "Teak " + tag);
        permitNo = "FP-17" + tag;
        long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 20, 'HUBER') RETURNING id
                """, Long.class, permitNo, licence, site, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 20)", permit, species);
        jdbc.update("INSERT INTO licence.permit_lots (permit_id, lot_id) VALUES (?, ?)", permit, lot);
        jdbc.update("INSERT INTO felling.teams (team_code, name) VALUES (?, ?)", "T17-" + tag, "Team " + tag);
        long tree = jdbc.queryForObject("""
                INSERT INTO site.trees (tag_no, lot_id, species_id, girth_cm, height_m, status) VALUES (?, ?, ?, 150, 20, 'APPROVED') RETURNING id
                """, Long.class, "T17-" + tag, lot, species);
        long person = createUser("FORESTRY_SUPERVISOR");
        jdbc.update("UPDATE auth.users SET full_name = ? WHERE id = ?", "Coordinator " + tag, person);
        signInAs("FIELD_TEAM");

        Map<String, Object> felled = new LinkedHashMap<>();
        felled.put("fellingDate", today.toString());
        felled.put("treeRecordId", String.valueOf(tree));
        felled.put("teamId", "T17-" + tag);
        felled.put("coordinator", "Coordinator " + tag);
        felled.put("actualLength", 12);
        felled.put("actualDiameter", 50);
        felled.put("logCount", 3);
        felledId = body(call(postJson("/api/v1/felling/felled-trees", felled)).andExpect(status().isCreated())).get("id").asText();
    }

    private static Map<String, Object> pieces(double... sizes) {
        List<Map<String, Object>> list = new java.util.ArrayList<>();
        for (int i = 0; i < sizes.length; i += 2) {
            list.add(Map.of("length", sizes[i], "diameter", sizes[i + 1]));
        }
        return Map.of("pieces", list, "remarks", "Cross-cut at the landing");
    }

    @Test
    void taggingGivesEachLogAnIdAndMovesTheTreeToLogged() throws Exception {
        JsonNode logs = body(call(postJson("/api/v1/felling/felled-trees/{id}/logs", pieces(4, 54, 4, 50, 4, 46), felledId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].logId").value(org.hamcrest.Matchers.startsWith("LOG-")))
                .andExpect(jsonPath("$[0].sequence").value(1))
                .andExpect(jsonPath("$[0].ofLogs").value(3))
                .andExpect(jsonPath("$[0].treeId").value("T17-" + tag))
                .andExpect(jsonPath("$[0].permitId").value(permitNo))
                .andExpect(jsonPath("$[0].species").value("Teak " + tag))
                .andExpect(jsonPath("$[0].siteLot").value("Knuckles " + tag + " / L2"))
                .andExpect(jsonPath("$[0].felledRecordId").value(felledId))
                .andExpect(jsonPath("$[0].diameter").value(54))
                // Huber: pi x 0.27^2 x 4 = 0.916 m3
                .andExpect(jsonPath("$[0].volumeM3").value(0.916))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].printCount").value(0))
                .andExpect(jsonPath("$[0].remarks").value("Cross-cut at the landing"))
                .andExpect(jsonPath("$[0].history[0].action").value("TAGGED")));
        call(getJson("/api/v1/felling/felled-trees/{id}", felledId)).andExpect(jsonPath("$.status").value("LOGGED"))
                .andExpect(jsonPath("$.history[1].action").value("LOGGED"));
        assertThat(logs.get(0).get("logId").asText()).isNotEqualTo(logs.get(1).get("logId").asText());

        // Tagging the same tree again is refused.
        call(postJson("/api/v1/felling/felled-trees/{id}/logs", pieces(4, 40), felledId)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_TAGGED"));

        // Printing counts up; the list is a page.
        call(postJson("/api/v1/felling/logs/printed", Map.of("ids", List.of(logs.get(0).get("id").asText())))).andExpect(status().isNoContent());
        call(getJson("/api/v1/felling/logs?felledRecordId={id}", felledId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items[2].printCount").value(1))
                .andExpect(jsonPath("$.items[2].history[1].action").value("PRINTED"));
    }

    @Test
    void correctionsAndVoidsKeepTheHistory() throws Exception {
        JsonNode logs = body(call(postJson("/api/v1/felling/felled-trees/{id}/logs", pieces(6, 50, 6, 44), felledId))
                .andExpect(status().isCreated()));
        String first = logs.get(0).get("id").asText();
        String second = logs.get(1).get("id").asText();

        call(putJson("/api/v1/felling/logs/{id}", Map.of("length", 5.5, "diameter", 50, "reason", "Tape was misread"), first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length").value(5.5))
                .andExpect(jsonPath("$.history[1].action").value("CORRECTED"))
                .andExpect(jsonPath("$.history[1].changes[0].key").value("logTags.field.length"))
                .andExpect(jsonPath("$.history[1].changes[0].from").value("6"))
                .andExpect(jsonPath("$.history[1].changes[0].to").value("5.5"));

        // A log that left the site is changed by transport / the yard, not here.
        jdbc.update("UPDATE felling.logs SET status = 'IN_TRANSIT' WHERE id = ?", Long.valueOf(second));
        call(postJson("/api/v1/felling/logs/{id}/void", Map.of("reason", "Tagged twice by mistake"), second))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MOVED"));
        call(getJson("/api/v1/felling/logs/{id}", second)).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.stage").value("IN_TRANSIT"));
        jdbc.update("UPDATE felling.logs SET status = 'ACTIVE' WHERE id = ?", Long.valueOf(second));

        call(postJson("/api/v1/felling/logs/{id}/void", Map.of("reason", "Tagged twice by mistake"), first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"));
        call(postJson("/api/v1/felling/logs/{id}/void", Map.of("reason", "Tagged twice by mistake"), first))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VOIDED"));
        call(getJson("/api/v1/felling/felled-trees/{id}", felledId)).andExpect(jsonPath("$.status").value("LOGGED"));

        // With its last log voided the tree can be tagged again.
        call(postJson("/api/v1/felling/logs/{id}/void", Map.of("reason", "Wrong tree entirely"), second)).andExpect(status().isOk());
        call(getJson("/api/v1/felling/felled-trees/{id}", felledId)).andExpect(jsonPath("$.status").value("PENDING_LOGS"));
        call(postJson("/api/v1/felling/felled-trees/{id}/logs", pieces(12, 48), felledId)).andExpect(status().isCreated());
    }
}
