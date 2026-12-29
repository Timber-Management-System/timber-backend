package lk.timbertrack.reporting.fr54_traceability_audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TraceabilityAuditIntegrationTest extends ApiTestBase {

    private static final String URL = "/api/v1/reports/traceability";

    private String tag;
    private String permitNo;
    private long brokenTree;

    @BeforeEach
    void chain() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        Long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-T" + tag, today.minusYears(1), today.plusYears(1));
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "T-" + tag, "Kandy " + tag);
        Long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "TT" + tag, "Teak " + tag);
        permitNo = "FP-T" + tag;
        Long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issued_on, valid_from, expires_on, status, total_quota_m3)
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', 10) RETURNING id
                """, Long.class, permitNo, licence, site, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 10)", permit, species);
        Long wo = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, site_id, permit_id) VALUES (?, ?, ?) RETURNING id", Long.class,
                "WO-T" + tag, site, permit);
        Long tree = jdbc.queryForObject("""
                INSERT INTO felling.felled_trees (work_order_id, species_id, felled_on, total_volume_m3, status) VALUES (?, ?, ?, 6, 'LOGGED') RETURNING id
                """, Long.class, wo, species, today.minusDays(10));
        Long l1 = log("LOG-T" + tag + "-1", tree, species, "RECEIVED");
        log("LOG-T" + tag + "-2", tree, species, "IN_TRANSIT");

        // A tree whose work order has no permit: its log breaks BR-03.
        Long loose = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, site_id) VALUES (?, ?) RETURNING id", Long.class, "WO-L" + tag, site);
        brokenTree = jdbc.queryForObject("""
                INSERT INTO felling.felled_trees (work_order_id, species_id, felled_on, total_volume_m3, status) VALUES (?, ?, ?, 1, 'LOGGED') RETURNING id
                """, Long.class, loose, species, today.minusDays(9));
        log("LOG-B" + tag, brokenTree, species, "ACTIVE");

        // L1 loaded 3, received 2.98 (within the 2% tolerance).
        Long trip = jdbc.queryForObject("INSERT INTO transport.trips (trip_no, loaded_m3) VALUES (?, 3) RETURNING id", Long.class, "TR-T" + tag);
        jdbc.update("INSERT INTO transport.trip_logs (trip_id, log_id, volume_m3, received) VALUES (?, ?, 3, true)", trip, l1);
        Long receipt = jdbc.queryForObject("INSERT INTO sawmill.log_receipts (receipt_no, trip_id, status) VALUES (?, ?, 'CONFIRMED') RETURNING id",
                Long.class, "RC-T" + tag, trip);
        jdbc.update("INSERT INTO sawmill.log_receipt_lines (receipt_id, log_id, volume_m3) VALUES (?, ?, 2.98)", receipt, l1);

        Long order = jdbc.queryForObject("INSERT INTO sawmill.processing_orders (order_no, species_id, status) VALUES (?, ?, 'COMPLETED') RETURNING id",
                Long.class, "PO-T" + tag, species);
        jdbc.update("INSERT INTO sawmill.processing_inputs (order_id, log_id, volume_m3) VALUES (?, ?, 2.98)", order, l1);
        Long output = jdbc.queryForObject("""
                INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, produced_on, total_m3, status)
                VALUES (?, ?, ?, ?, 1.6, 'POSTED') RETURNING id
                """, Long.class, "OUT-T" + tag, order, "FT-T" + tag, today.minusDays(5));
        Long item = jdbc.queryForObject("INSERT INTO inventory.stock_items (item_code, species_id, on_hand_m3) VALUES (?, ?, 0) RETURNING id",
                Long.class, "SI-T" + tag, species);
        jdbc.update("INSERT INTO sawmill.production_output_lines (output_id, product, volume_m3, stock_item_id) VALUES (?, 'Teak planks', 1.6, ?)",
                output, item);

        Long customer = jdbc.queryForObject("INSERT INTO sales.customers (customer_code, name) VALUES (?, ?) RETURNING id", Long.class,
                "C-T" + tag, "Lanka Builders " + tag);
        Long so = jdbc.queryForObject("INSERT INTO sales.sales_orders (order_no, customer_id, status) VALUES (?, ?, 'DISPATCHED') RETURNING id",
                Long.class, "SO-T" + tag, customer);
        Long dispatch = jdbc.queryForObject("INSERT INTO sales.dispatches (dispatch_no, order_id, status) VALUES (?, ?, 'DELIVERED') RETURNING id",
                Long.class, "DN-T" + tag, so);
        jdbc.update("INSERT INTO sales.dispatch_lines (dispatch_id, stock_item_id, quantity_m3) VALUES (?, ?, 1.6)", dispatch, item);
        jdbc.update("INSERT INTO sales.invoices (invoice_no, customer_id, order_id, dispatch_id, issue_date, status) VALUES (?, ?, ?, ?, ?, 'ISSUED')",
                "INV-T" + tag, customer, so, dispatch, today.minusDays(2));
    }

    private Long log(String no, Long tree, Long species, String status) {
        return jdbc.queryForObject("INSERT INTO felling.logs (log_no, felled_tree_id, species_id, volume_m3, status) VALUES (?, ?, ?, 3, ?) RETURNING id",
                Long.class, no, tree, species, status);
    }

    private static Map<String, JsonNode> byId(JsonNode nodes) {
        Map<String, JsonNode> m = new HashMap<>();
        nodes.forEach(n -> m.put(n.get("id").asText(), n));
        return m;
    }

    @Test
    void buildsTheChainAndReconcilesThePermit() throws Exception {
        signInAs("AUDITOR");
        JsonNode data = body(call(getJson(URL)).andExpect(status().isOk()));
        assertThat(data.get("tolerancePercent").decimalValue()).isEqualByComparingTo("2.0");
        Map<String, JsonNode> nodes = byId(data.get("nodes"));

        assertThat(nodes.get(permitNo).get("kind").asText()).isEqualTo("PERMIT");
        assertThat(nodes.get(permitNo).get("sub").asText()).isEqualTo("Kandy " + tag + " · Teak " + tag);
        JsonNode l1 = nodes.get("LOG-T" + tag + "-1");
        assertThat(l1.get("loadedM3").decimalValue()).isEqualByComparingTo("3");
        assertThat(l1.get("receivedM3").decimalValue()).isEqualByComparingTo("2.98");
        assertThat(nodes.get("LOG-T" + tag + "-2").has("receivedM3")).isFalse();
        String tree = l1.get("parents").get(0).asText();
        assertThat(nodes.get(tree).get("parents").get(0).asText()).isEqualTo(permitNo);
        assertThat(nodes.get("PO-T" + tag).get("parents").get(0).asText()).isEqualTo("LOG-T" + tag + "-1");
        assertThat(nodes.get("FT-T" + tag).get("parents").get(0).asText()).isEqualTo("PO-T" + tag);
        assertThat(nodes.get("FT-T" + tag).get("sub").asText()).isEqualTo("Teak planks");
        assertThat(nodes.get("INV-T" + tag).get("parents").get(0).asText()).isEqualTo("FT-T" + tag);
        assertThat(nodes.get("C-T" + tag).get("label").asText()).isEqualTo("Lanka Builders " + tag);
        assertThat(nodes.get("C-T" + tag).get("parents").get(0).asText()).isEqualTo("INV-T" + tag);
        assertThat(nodes.get("LOG-B" + tag).get("parents").get(0).asText()).isEqualTo("TREE-" + brokenTree);

        JsonNode row = null;
        for (JsonNode r : data.get("rows")) {
            if (r.get("permit").asText().equals(permitNo)) {
                row = r;
            }
        }
        assertThat(row.get("status").asText()).isEqualTo("IN_TRANSIT");
        assertThat(row.get("felledM3").decimalValue()).isEqualByComparingTo("6");
        assertThat(row.get("receivedM3").decimalValue()).isEqualByComparingTo("2.98");
        assertThat(row.get("inTransitM3").decimalValue()).isEqualByComparingTo("3");
        assertThat(row.get("transportDiffM3").decimalValue()).isEqualByComparingTo("-0.02");
        assertThat(row.get("outputM3").decimalValue()).isEqualByComparingTo("1.6");
        assertThat(row.get("soldM3").decimalValue()).isEqualByComparingTo("1.6");
        assertThat(row.get("inYardM3").decimalValue()).isEqualByComparingTo("0");

        // 1 m³ more felled than the 10 m³ quota.
        jdbc.update("UPDATE licence.felling_permits SET total_quota_m3 = 5 WHERE permit_no = ?", permitNo);
        JsonNode over = body(call(getJson(URL)).andExpect(status().isOk()));
        for (JsonNode r : over.get("rows")) {
            if (r.get("permit").asText().equals(permitNo)) {
                assertThat(r.get("status").asText()).isEqualTo("OVER_QUOTA");
            }
        }

        String csv = new String(call(get(URL + "?format=csv")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(),
                StandardCharsets.UTF_8);
        assertThat(csv).contains(permitNo + ",Kandy " + tag + ",5,6,2.98,3,-0.02,0.67,2.98,1.6,1.6,0,over quota");
        assertThat(csv).contains("LOG-B" + tag + ",Teak " + tag + " · 3 m³,Tree has no permit");
        byte[] pdf = call(get(URL + "?format=pdf")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        byte[] xlsx = call(get(URL + "?format=xlsx")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(xlsx, 0, 2, StandardCharsets.US_ASCII)).isEqualTo("PK");
    }

    @Test
    void sharesAndRevokesWithChecks() throws Exception {
        signInAs("MANAGEMENT");
        LocalDate today = CompanyClock.today();
        Map<String, Object> in = new LinkedHashMap<>();
        in.put("recipient", "  Forest Department range office ");
        in.put("email", "range@forest.example.lk");
        in.put("scope", permitNo.toLowerCase());
        in.put("expiresOn", today.plusDays(7).toString());
        JsonNode link = body(call(postJson(URL + "/shared-links", in)).andExpect(status().isCreated()));
        assertThat(link.get("recipient").asText()).isEqualTo("Forest Department range office");
        assertThat(link.get("scope").asText()).isEqualTo(permitNo);
        assertThat(link.has("revokedAt")).isFalse();
        String id = link.get("id").asText();
        assertThat(body(call(getJson(URL + "/shared-links")).andExpect(status().isOk())).findValuesAsText("id")).contains(id);

        Map<String, Object> bad = new LinkedHashMap<>(in);
        bad.put("email", "not-an-email");
        call(postJson(URL + "/shared-links", bad)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_RECIPIENT"));
        bad = new LinkedHashMap<>(in);
        bad.put("expiresOn", today.plusDays(31).toString());
        call(postJson(URL + "/shared-links", bad)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_EXPIRY"));
        bad.put("expiresOn", today.toString());
        call(postJson(URL + "/shared-links", bad)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_EXPIRY"));
        bad = new LinkedHashMap<>(in);
        bad.put("scope", "FP-NOPE");
        call(postJson(URL + "/shared-links", bad)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_SCOPE"));

        JsonNode revoked = body(call(postJson(URL + "/shared-links/{id}/revoke", Map.of(), id)).andExpect(status().isOk()));
        assertThat(revoked.has("revokedAt")).isTrue();
        assertThat(revoked.get("revokedBy").asText()).isNotBlank();
        call(postJson(URL + "/shared-links/{id}/revoke", Map.of(), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_REVOKED"));
        call(postJson(URL + "/shared-links/{id}/revoke", Map.of(), 999999999)).andExpect(status().isNotFound());
        Integer audits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'reporting.trace_shares' AND entity_id = ?",
                Integer.class, Long.valueOf(id));
        assertThat(audits).isEqualTo(2);

        signInAs("AUDITOR");
        call(getJson(URL + "/shared-links")).andExpect(status().isForbidden());
        call(postJson(URL + "/shared-links", in)).andExpect(status().isForbidden());
        signInAs("SALES");
        call(getJson(URL + "/shared-links")).andExpect(status().isForbidden());
    }
}
