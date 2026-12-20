package lk.timbertrack.site.fr10_site_lot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SiteLotIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/site-tree/site-lots";

    private String tag;
    private String siteName;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        siteName = "Ratnapura South " + tag;
    }

    private Map<String, Object> lot(String site, String lotNo, String district, Object area, String permit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteName", site);
        m.put("lotNumber", lotNo);
        m.put("district", district);
        m.put("gnDivision", "Pelmadulla");
        m.put("owner", "State forest");
        m.put("ownershipType", "STATE");
        m.put("area", area);
        m.put("permit", permit);
        m.put("accessNotes", "Dry-season road only");
        m.put("latitude", 6.6828);
        m.put("longitude", 80.3992);
        return m;
    }

    /** A licence and a PENDING felling permit (FR-04, FR-05) on {@code site} covering {@code lots}. */
    private String permitOn(String site, List<String> lots, String n) throws Exception {
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        String licenceNo = "LIC-SL" + tag + n;
        call(postJson("/api/v1/licence-permit/licences", Map.of("licenceNumber", licenceNo, "licenceType", "TIMBER_DEALER",
                "issuingAuthority", "Forest Department", "issueDate", today.minusMonths(1).toString(),
                "expiryDate", today.plusMonths(6).toString()))).andExpect(status().isCreated());
        String teak = "Teak " + tag + n;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false)", "T" + tag + n, teak);
        String permitNo = "FP-SL-" + tag + n;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitNo", permitNo);
        m.put("licenceNo", licenceNo);
        m.put("issuedBy", "Forest Department");
        m.put("validFrom", today.toString());
        m.put("validUntil", today.plusMonths(3).toString());
        m.put("site", site);
        m.put("lots", lots);
        m.put("species", List.of(teak));
        m.put("quotaType", "VOLUME");
        m.put("quotaM3", 50);
        m.put("speciesQuotas", List.of());
        m.put("notes", "");
        m.put("draft", false);
        call(postJson("/api/v1/licence-permit/felling-permits", m)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
        return permitNo;
    }

    @Test
    void registerEditLinkAndClose() throws Exception {
        signInAs("FORESTRY_SUPERVISOR");
        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("districts")).hasSize(25);

        JsonNode lot1 = body(call(postJson(BASE, lot(siteName, "Lot 1", "ratnapura", 12.5, ""))).andExpect(status().isCreated()));
        String id1 = lot1.get("id").asText();
        assertThat(lot1.get("district").asText()).isEqualTo("Ratnapura");
        assertThat(lot1.get("status").asText()).isEqualTo("SURVEY_PENDING");
        assertThat(lot1.get("siteCode").asText()).startsWith("SITE-");
        assertThat(lot1.get("treeCount").asInt()).isZero();
        assertThat(lot1.path("permit").isMissingNode()).isTrue();

        call(postJson(BASE, lot(siteName.toLowerCase(), "lot 1", "Ratnapura", 3, "")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_LOT"));
        call(postJson(BASE, lot(siteName, "Lot 2", "Galle", 3, "")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("SITE_DISTRICT_MISMATCH"));
        call(postJson(BASE, lot(siteName, "Lot 2", "Atlantis", 3, "")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_DISTRICT"));
        call(postJson(BASE, lot(siteName, "Lot 2", "Ratnapura", -1, ""))).andExpect(status().isBadRequest());

        JsonNode lot2 = body(call(postJson(BASE, lot(siteName, "Lot 2", "Ratnapura", 4.2, ""))).andExpect(status().isCreated()));
        String id2 = lot2.get("id").asText();
        assertThat(lot2.get("siteId").asText()).isEqualTo(lot1.get("siteId").asText());
        Long siteId = lot1.get("siteId").asLong();
        assertThat(jdbc.queryForObject("SELECT area_ha FROM site.sites WHERE id = ?", BigDecimal.class, siteId)).isEqualByComparingTo("16.7");

        // A permit recorded in FR-05 on Lot 1; Lot 2 is added to it from here.
        String permitNo = permitOn(siteName, List.of("Lot 1"), "A");
        signInAs("FORESTRY_SUPERVISOR");
        JsonNode linkable = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk())).get("permits");
        assertThat(linkable.findValuesAsText("permitNo")).contains(permitNo);
        assertThat(body(call(getJson(BASE + "/{id}", id1))).get("permit").asText()).isEqualTo(permitNo);

        Map<String, Object> edit = lot(siteName, "Lot 2", "Ratnapura", 4.5, permitNo);
        edit.put("version", lot2.get("version").asLong());
        JsonNode linked = body(call(putJson(BASE + "/{id}", edit, id2)).andExpect(status().isOk()));
        assertThat(linked.get("permit").asText()).isEqualTo(permitNo);
        assertThat(linked.get("area").decimalValue()).isEqualByComparingTo("4.5");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM licence.permit_lots pl JOIN licence.felling_permits p ON p.id = pl.permit_id
                 WHERE p.permit_no = ? AND pl.lot_id = ?""", Integer.class, permitNo, Long.valueOf(id2))).isEqualTo(1);

        // Stale version, clearing the permit, moving a linked lot.
        call(putJson(BASE + "/{id}", edit, id2)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        Map<String, Object> clear = lot(siteName, "Lot 2", "Ratnapura", 4.5, "");
        call(putJson(BASE + "/{id}", clear, id2)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PERMIT_LINKED"));
        call(putJson(BASE + "/{id}", lot("Elsewhere " + tag, "Lot 2", "Ratnapura", 4.5, permitNo), id2))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        // A permit on another site can't take these lots.
        call(postJson(BASE, lot("Kegalle Block " + tag, "Lot 1", "Kegalle", 2, ""))).andExpect(status().isCreated());
        String otherPermit = permitOn("Kegalle Block " + tag, List.of("Lot 1"), "B");
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(BASE, lot(siteName, "Lot 3", "Ratnapura", 1, otherPermit)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("PERMIT_OTHER_SITE"));
        call(postJson(BASE, lot(siteName, "Lot 3", "Ratnapura", 1, "FP-NONE-" + tag)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("PERMIT_NOT_LINKABLE"));

        // Surveyed trees make the lot ACTIVE (FR-11 writes them); rejected trees don't count.
        jdbc.update("INSERT INTO site.trees (tag_no, lot_id) VALUES (?, ?)", "T-" + tag + "-1", Long.valueOf(id1));
        jdbc.update("INSERT INTO site.trees (tag_no, lot_id, status) VALUES (?, ?, 'REJECTED')", "T-" + tag + "-2", Long.valueOf(id2));
        JsonNode page = body(call(getJson(BASE + "?q={q}&permit={p}", tag, permitNo)).andExpect(status().isOk()));
        assertThat(page.get("totalItems").asInt()).isEqualTo(2);
        assertThat(page.get("items").get(0).get("status").asText()).isEqualTo("ACTIVE");
        assertThat(page.get("items").get(0).get("treeCount").asInt()).isEqualTo(1);
        assertThat(page.get("items").get(1).get("status").asText()).isEqualTo("SURVEY_PENDING");
        assertThat(body(call(getJson(BASE + "?q={q}&status=ACTIVE", tag))).get("totalItems").asInt()).isEqualTo(1);
        call(getJson(BASE + "?status=GONE")).andExpect(status().isBadRequest());

        // Closing needs TREES_FELLING approve and a reason; the last open lot closes the site.
        signInAs("FIELD_TEAM");
        call(postJson(BASE + "/{id}/close", Map.of("reason", "Felling finished on this lot"), id1)).andExpect(status().isForbidden());
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(BASE + "/{id}/close", Map.of("reason", "done"), id1))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode closed = body(call(postJson(BASE + "/{id}/close", Map.of("reason", "Felling finished on this lot"), id1))
                .andExpect(status().isOk()));
        assertThat(closed.get("status").asText()).isEqualTo("CLOSED");
        assertThat(closed.get("closedReason").asText()).isEqualTo("Felling finished on this lot");
        call(putJson(BASE + "/{id}", lot(siteName, "Lot 1", "Ratnapura", 12.5, permitNo), id1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));
        assertThat(jdbc.queryForObject("SELECT status FROM site.sites WHERE id = ?", String.class, siteId)).isEqualTo("SURVEY_PENDING");

        call(postJson(BASE + "/{id}/close", Map.of("reason", "Felling finished on this lot"), id2)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM site.sites WHERE id = ?", String.class, siteId)).isEqualTo("CLOSED");
        call(postJson(BASE, lot(siteName, "Lot 9", "Ratnapura", 1, "")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'site.lots' AND action = 'CLOSE' AND entity_id IN (?, ?)",
                Integer.class, Long.valueOf(id1), Long.valueOf(id2))).isEqualTo(2);
    }
}
