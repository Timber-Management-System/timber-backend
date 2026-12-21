package lk.timbertrack.inventory.fr32_stock_take_alerts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** The stock take page's line-by-line flow: sessions, lines, reconcile (BR-07, BR-09) and send back. */
class StockTakeLineIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/inventory/stock-take";

    @Test
    void linesAreListedReconciledOneByOneAndSentBack() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        long location = jdbc.queryForObject(
                "INSERT INTO inventory.locations (code, name, type, active) VALUES (?, ?, 'YARD', true) RETURNING id",
                Long.class, "LOC-" + tag, "Yard " + tag);
        long low = item("LOW-" + tag, location, "4.500", "10.000");
        long ok = item("OK-" + tag, location, "8.000", "1.000");

        long counter = signInAs("YARD_MANAGER");
        long session = body(call(postJson(BASE + "/records", Map.of("locationId", location, "countDate", "2026-12-16")))
                .andExpect(status().isCreated())).get("id").asLong();
        call(postJson(BASE + "/records/{id}/counts", Map.of("itemId", low, "physicalM3", 3.75), session))
                .andExpect(status().isCreated());
        call(postJson(BASE + "/records/{id}/counts", Map.of("itemId", ok, "physicalM3", 7.5), session))
                .andExpect(status().isCreated());

        call(getJson(BASE + "/sessions")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sessionNo)].locationName").isNotEmpty());
        var lines = body(call(getJson(BASE + "/lines?sessionId=" + session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].itemCode").value("LOW-" + tag))
                .andExpect(jsonPath("$[0].location").value("Yard " + tag))
                .andExpect(jsonPath("$[0].status").value("VARIANCE"))
                .andExpect(jsonPath("$[0].countedBy").value("Test YARD_MANAGER")));
        String lowLine = lines.get(0).get("id").asText();
        String okLine = lines.get(1).get("id").asText();

        Map<String, Object> reconcile = Map.of("adjustmentType", "WRITE_OFF_SHRINKAGE", "reasonCode", "Trimming loss",
                "auditNote", "Checked the stack twice");
        // BR-07: the person who counted cannot approve the difference.
        call(postJson(BASE + "/lines/{id}/approve", reconcile, lowLine)).andExpect(status().isForbidden());

        signInAs("YARD_MANAGER");
        call(postJson(BASE + "/lines/{id}/approve", Map.of("adjustmentType", "LOST", "auditNote", "x"), lowLine))
                .andExpect(status().isBadRequest());
        call(postJson(BASE + "/lines/{id}/approve", reconcile, lowLine)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOW_STOCK"))
                .andExpect(jsonPath("$.decisionReason").value("Checked the stack twice"))
                .andExpect(jsonPath("$.adjustmentId").isNotEmpty());
        // BR-09: the difference is booked as an adjustment, never by changing the stock directly.
        assertThat(jdbc.queryForObject("""
                SELECT type || ' ' || quantity_m3 FROM inventory.stock_adjustments a
                  JOIN inventory.stock_take_counts c ON c.adjustment_id = a.id WHERE c.id = ?
                """, String.class, Long.parseLong(lowLine))).isEqualTo("WRITE_OFF_SHRINKAGE -0.750");
        call(postJson(BASE + "/lines/{id}/approve", reconcile, lowLine)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        call(postJson(BASE + "/lines/{id}/reject", Map.of("reason", " "), okLine)).andExpect(status().isBadRequest());
        call(postJson(BASE + "/lines/{id}/reject", Map.of("reason", "Count the back row again"), okLine))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.decisionReason").value("Count the back row again"));

        signInAs("AUDITOR");
        call(getJson(BASE + "/lines?sessionId=" + session)).andExpect(status().isOk());
        call(postJson(BASE + "/lines/{id}/reject", Map.of("reason", "Count again please"), okLine))
                .andExpect(status().isForbidden());
        assertThat(counter).isPositive();
    }

    private long item(String code, long location, String onHand, String min) {
        return jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, grade, location_id, on_hand_m3, reserved_m3,
                                                   min_threshold_m3, status)
                VALUES (?, 'SAWN_TIMBER', 'A', ?, ?::numeric, 0, ?::numeric, 'AVAILABLE') RETURNING id
                """, Long.class, code, location, onHand, min);
    }
}
