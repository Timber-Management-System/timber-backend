package lk.timbertrack.site.fr12_tree_approval;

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

class TreeApprovalIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/site-tree/tree-approvals";

    private String tag;
    private String site;
    private long lotId;
    private String teak;
    private String hora;
    private String permitNo;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        site = "Matara Reserve " + tag;
        teak = "Teak " + tag;
        hora = "Hora " + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false), (?, ?, false)", "TK" + tag, teak,
                "HR" + tag, hora);

        signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", site);
        lot.put("lotNumber", "Lot 1");
        lot.put("district", "Matara");
        lot.put("owner", "State forest");
        lot.put("ownershipType", "STATE");
        lot.put("area", 15);
        lot.put("latitude", 6.1013);
        lot.put("longitude", 80.4762);
        lotId = body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();

        // An ACTIVE felling permit for Teak only, 5 m3 (FR-04, FR-05; maker and checker are different people).
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        String licenceNo = "LIC-TA" + tag;
        call(postJson("/api/v1/licence-permit/licences", Map.of("licenceNumber", licenceNo, "licenceType", "TIMBER_DEALER",
                "issuingAuthority", "Forest Department", "issueDate", today.minusMonths(1).toString(),
                "expiryDate", today.plusMonths(6).toString()))).andExpect(status().isCreated());
        permitNo = "FP-TA-" + tag;
        Map<String, Object> permit = new LinkedHashMap<>();
        permit.put("permitNo", permitNo);
        permit.put("licenceNo", licenceNo);
        permit.put("issuedBy", "Forest Department");
        permit.put("validFrom", today.toString());
        permit.put("validUntil", today.plusMonths(3).toString());
        permit.put("site", site);
        permit.put("lots", List.of("Lot 1"));
        permit.put("species", List.of(teak));
        permit.put("quotaType", "VOLUME");
        permit.put("quotaM3", 5);
        permit.put("speciesQuotas", List.of());
        permit.put("draft", false);
        long permitId = body(call(postJson("/api/v1/licence-permit/felling-permits", permit)).andExpect(status().isCreated())).get("id").asLong();
        signInAs("COMPLIANCE");
        call(postJson("/api/v1/licence-permit/felling-permits/{id}/approve", Map.of(), permitId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    private long survey(String species) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteLotId", lotId);
        m.put("species", species);
        m.put("girth", 180);
        m.put("height", 22);
        m.put("latitude", 6.1015);
        m.put("longitude", 80.4765);
        m.put("photo", "tree.jpg");
        return body(call(postJson("/api/v1/site-tree/trees", m)).andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void approveRejectReopenAndBulk() throws Exception {
        signInAs("FIELD_TEAM");
        long a = survey(teak);   // 2.836 m3
        long b = survey(teak);   // 2.836 m3: together over the 5 m3 quota
        long c = survey(hora);   // not on the permit
        call(postJson(BASE + "/{id}/approve", Map.of(), a)).andExpect(status().isForbidden());

        // BR-07: the supervisor can't approve a tree they surveyed.
        signInAs("FORESTRY_SUPERVISOR");
        long own = survey(teak);
        call(postJson(BASE + "/{id}/approve", Map.of(), own))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        signInAs("FORESTRY_SUPERVISOR");
        JsonNode pending = body(call(getJson(BASE + "/{id}", a)).andExpect(status().isOk()));
        assertThat(pending.get("status").asText()).isEqualTo("PENDING");
        assertThat(pending.get("permitId").asText()).isEqualTo(permitNo);
        assertThat(pending.get("permit").get("species").get(0).asText()).isEqualTo(teak);
        assertThat(pending.get("isProtected").asBoolean()).isFalse();
        assertThat(pending.get("quotaLeftM3").decimalValue()).isEqualByComparingTo("5");

        JsonNode approved = body(call(postJson(BASE + "/{id}/approve", Map.of("note", "Checked on site"), a)).andExpect(status().isOk()));
        assertThat(approved.get("status").asText()).isEqualTo("APPROVED");
        assertThat(approved.get("history").get(0).get("action").asText()).isEqualTo("APPROVED");
        assertThat(approved.get("history").get(0).get("note").asText()).isEqualTo("Checked on site");
        call(postJson(BASE + "/{id}/approve", Map.of(), a)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_PENDING"));

        // BR-01: the approved tree is committed from the quota, so the next one no longer fits.
        JsonNode overQuota = body(call(postJson(BASE + "/{id}/approve", Map.of(), b))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("APPROVAL_CHECKS_FAILED")));
        assertThat(overQuota.get("details").get("failed").get(0).asText()).isEqualTo("quotaEnough");
        JsonNode wrongSpecies = body(call(postJson(BASE + "/{id}/approve", Map.of(), c)).andExpect(status().isUnprocessableEntity()));
        assertThat(wrongSpecies.get("details").get("failed").toString()).contains("speciesOnPermit");
        assertThat(body(call(getJson(BASE + "/{id}", b))).get("committedM3").decimalValue()).isEqualByComparingTo("2.836");

        // Reject needs a reason; re-open brings a decided tree back.
        call(postJson(BASE + "/{id}/reject", Map.of("reason", "short"), b))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode rejected = body(call(postJson(BASE + "/{id}/reject", Map.of("reason", "Girth looks wrong; measure again"), b))
                .andExpect(status().isOk()));
        assertThat(rejected.get("status").asText()).isEqualTo("REJECTED");
        call(postJson(BASE + "/{id}/reopen", Map.of("reason", "Remeasured, girth is right"), c))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_DECIDED"));
        JsonNode reopened = body(call(postJson(BASE + "/{id}/reopen", Map.of("reason", "Remeasured, girth is right"), b)).andExpect(status().isOk()));
        assertThat(reopened.get("status").asText()).isEqualTo("PENDING");
        assertThat(reopened.get("history").findValuesAsText("action")).containsExactly("REJECTED", "REOPENED");
        // FR-11: a rejected tree can be corrected; approved ones can't.
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE id = ?", String.class, b)).isEqualTo("PENDING_APPROVAL");

        // Bulk: A is re-opened first; then A passes and C fails on its own.
        call(postJson(BASE + "/{id}/reopen", Map.of("reason", "Approve again in the bulk run"), a)).andExpect(status().isOk());
        JsonNode bulk = body(call(postJson(BASE + "/bulk-approve", Map.of("treeIds", List.of(a, c), "note", "Bulk run"))).andExpect(status().isOk()));
        assertThat(bulk.get("approved").asInt()).isEqualTo(1);
        assertThat(bulk.get("failed").asInt()).isEqualTo(1);
        assertThat(bulk.get("results").get(1).get("code").asText()).isEqualTo("APPROVAL_CHECKS_FAILED");
        assertThat(bulk.get("results").get(1).get("failedChecks").toString()).contains("speciesOnPermit");
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE id = ?", String.class, a)).isEqualTo("APPROVED");

        // The queue: filters and pending first.
        JsonNode queue = body(call(getJson(BASE + "?q={q}", tag)).andExpect(status().isOk()));
        assertThat(queue.get("totalItems").asInt()).isEqualTo(4);
        assertThat(queue.get("items").get(0).get("status").asText()).isEqualTo("PENDING");
        assertThat(body(call(getJson(BASE + "?q={q}&status=APPROVED", tag))).get("totalItems").asInt()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.tree_approval_events WHERE tree_id IN (?, ?)", Integer.class, a, b))
                .isEqualTo(5);
    }
}
