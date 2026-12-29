package lk.timbertrack.felling.fr16_felled_trees;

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

/** FR-16 felled trees as the page uses them: record (BR-01 quota, BR-02), correct, void and the history. */
class FelledTreePageIntegrationTest extends ApiTestBase {

    private static final String URL = "/api/v1/felling/felled-trees";

    private String tag;
    private long lot;
    private long species;
    private long workOrder;
    private long tree;
    private String teamCode;
    private String coordinator;
    private String permitNo;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-16" + tag, today.minusYears(1), today.plusYears(1));
        long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "S16-" + tag,
                "Kanneliya " + tag);
        lot = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'L1') RETURNING id", Long.class, site);
        species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class,
                "S16" + tag, "Mahogany " + tag);
        permitNo = "FP-16" + tag;
        long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 5, 'HUBER') RETURNING id
                """, Long.class, permitNo, licence, site, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 5)", permit, species);
        jdbc.update("INSERT INTO licence.permit_lots (permit_id, lot_id) VALUES (?, ?)", permit, lot);
        teamCode = "T16-" + tag;
        long team = jdbc.queryForObject("INSERT INTO felling.teams (team_code, name) VALUES (?, ?) RETURNING id", Long.class, teamCode,
                "Team " + tag);
        workOrder = jdbc.queryForObject("""
                INSERT INTO felling.work_orders (wo_no, status, lot_id, permit_id, team_id) VALUES (?, 'IN_PROGRESS', ?, ?, ?) RETURNING id
                """, Long.class, "WO-16" + tag, lot, permit, team);
        tree = approvedTree("A");
        jdbc.update("INSERT INTO felling.work_order_trees (work_order_id, tree_id) VALUES (?, ?)", workOrder, tree);
        long person = createUser("FORESTRY_SUPERVISOR");
        coordinator = "Coordinator " + tag;
        jdbc.update("UPDATE auth.users SET full_name = ? WHERE id = ?", coordinator, person);
        signInAs("FIELD_TEAM");
    }

    private long approvedTree(String suffix) {
        return jdbc.queryForObject("""
                INSERT INTO site.trees (tag_no, lot_id, species_id, girth_cm, height_m, status) VALUES (?, ?, ?, 150, 20, 'APPROVED') RETURNING id
                """, Long.class, "T16-" + tag + suffix, lot, species);
    }

    private Map<String, Object> input(long treeId, double length, double diameter) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fellingDate", CompanyClock.today().toString());
        m.put("workOrderId", String.valueOf(workOrder));
        m.put("treeRecordId", String.valueOf(treeId));
        m.put("teamId", teamCode);
        m.put("coordinator", coordinator);
        m.put("actualLength", length);
        m.put("actualDiameter", diameter);
        m.put("logCount", 3);
        m.put("remarks", "Clean cut");
        return m;
    }

    @Test
    void recordingTakesTheQuotaAndMarksTheTreeFelled() throws Exception {
        // Huber: pi x (0.5 / 2)^2 x 10 = 1.963 m3
        JsonNode saved = body(call(postJson(URL, input(tree, 10, 50))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.recordId").value(org.hamcrest.Matchers.startsWith("FT-")))
                .andExpect(jsonPath("$.status").value("PENDING_LOGS"))
                .andExpect(jsonPath("$.volumeM3").value(1.963))
                .andExpect(jsonPath("$.treeId").value("T16-" + tag + "A"))
                .andExpect(jsonPath("$.siteLotId").value(String.valueOf(lot)))
                .andExpect(jsonPath("$.siteLot").value("Kanneliya " + tag + " / L1"))
                .andExpect(jsonPath("$.permitId").value(permitNo))
                .andExpect(jsonPath("$.species").value("Mahogany " + tag))
                .andExpect(jsonPath("$.teamId").value(teamCode))
                .andExpect(jsonPath("$.fellingTeam").value("Team " + tag))
                .andExpect(jsonPath("$.coordinator").value(coordinator))
                .andExpect(jsonPath("$.workOrderRef").value("WO-16" + tag))
                .andExpect(jsonPath("$.quotaEntryRefs.length()").value(1))
                .andExpect(jsonPath("$.history[0].action").value("RECORDED"))
                .andExpect(jsonPath("$.history[0].quota.key").value("felledTrees.quota.taken"))
                .andExpect(jsonPath("$.history[0].quota.values.permit").value(permitNo)));
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE id = ?", String.class, tree)).isEqualTo("FELLED");
        assertThat(jdbc.queryForObject("SELECT status FROM felling.work_order_trees WHERE tree_id = ?", String.class, tree)).isEqualTo("FELLED");
        assertThat(jdbc.queryForObject("SELECT used_m3 FROM licence.permit_species_quotas WHERE species_id = ?", Double.class, species))
                .isEqualTo(1.963);

        // The list is a page of the same records.
        call(getJson(URL + "?q={q}", "T16-" + tag)).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(saved.get("id").asText()));

        // The same tree twice is refused.
        call(postJson(URL, input(tree, 10, 50))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TREE_ALREADY_FELLED"));
    }

    @Test
    void treesThatMayNotBeFelledAndOverQuotaAreRefused() throws Exception {
        long protectedTree = approvedTree("P");
        jdbc.update("UPDATE site.trees SET status = 'PROTECTED' WHERE id = ?", protectedTree);
        call(postJson(URL, input(protectedTree, 5, 40))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TREE_PROTECTED"));

        long pending = approvedTree("Q");
        jdbc.update("UPDATE site.trees SET status = 'PENDING_APPROVAL' WHERE id = ?", pending);
        call(postJson(URL, input(pending, 5, 40))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TREE_NOT_APPROVED"));

        call(postJson(URL, input(999_999_999L, 5, 40))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TREE_NOT_FOUND"));

        // BR-01: pi x (1.2 / 2)^2 x 10 = 11.3 m3 is over the 5 m3 quota; nothing is saved.
        call(postJson(URL, input(tree, 10, 120))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QUOTA_EXCEEDED"));
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE id = ?", String.class, tree)).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM felling.felled_trees WHERE tree_id = ?", Integer.class, tree)).isZero();

        Map<String, Object> unknownTeam = input(tree, 5, 40);
        unknownTeam.put("teamId", "NO-SUCH-TEAM");
        call(postJson(URL, unknownTeam)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_TEAM"));
    }

    @Test
    void correctionsKeepTheHistoryAndVoidingFreesTheTree() throws Exception {
        String id = body(call(postJson(URL, input(tree, 10, 50))).andExpect(status().isCreated())).get("id").asText();

        Map<String, Object> fix = input(tree, 10, 60);
        fix.put("reason", "Diameter was misread");
        // pi x 0.3^2 x 10 = 2.827: the extra 0.864 m3 comes from the quota.
        call(putJson(URL + "/{id}", fix, id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.volumeM3").value(2.827))
                .andExpect(jsonPath("$.quotaEntryRefs.length()").value(2))
                .andExpect(jsonPath("$.history[1].action").value("CORRECTED"))
                .andExpect(jsonPath("$.history[1].note").value("Diameter was misread"))
                .andExpect(jsonPath("$.history[1].changes[0].key").value("felledTrees.field.diameter"))
                .andExpect(jsonPath("$.history[1].changes[0].from").value("50"))
                .andExpect(jsonPath("$.history[1].changes[0].to").value("60"))
                .andExpect(jsonPath("$.history[1].quota.key").value("felledTrees.quota.extra"));

        fix.put("reason", "short");
        call(putJson(URL + "/{id}", fix, id)).andExpect(status().isBadRequest());

        // A tree with tagged logs can't be voided until the logs are voided.
        long log = jdbc.queryForObject("INSERT INTO felling.logs (log_no, felled_tree_id) VALUES (?, ?) RETURNING id", Long.class,
                "LOG16-" + tag, Long.valueOf(id));
        call(postJson(URL + "/{id}/void", Map.of("reason", "Wrong tree recorded"), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HAS_LOGS"));
        jdbc.update("UPDATE felling.logs SET status = 'VOIDED' WHERE id = ?", log);

        call(postJson(URL + "/{id}/void", Map.of("reason", "Wrong tree recorded"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"))
                .andExpect(jsonPath("$.history[2].action").value("VOIDED"))
                .andExpect(jsonPath("$.history[2].quota.key").value("felledTrees.quota.notReturned"));
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE id = ?", String.class, tree)).isEqualTo("APPROVED");
        call(putJson(URL + "/{id}", input(tree, 10, 50), id)).andExpect(status().isBadRequest());
        fix.put("reason", "Trying again after void");
        call(putJson(URL + "/{id}", fix, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VOIDED"));

        // The freed tree can be recorded again.
        call(postJson(URL, input(tree, 4, 30))).andExpect(status().isCreated());
    }
}
