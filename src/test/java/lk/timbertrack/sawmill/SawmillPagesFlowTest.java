package lk.timbertrack.sawmill;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** FR-26/27/28: run a machine, record and post output, inspect the batch, then try to re-open it. */
class SawmillPagesFlowTest extends ApiTestBase {

    private static final String SHEETS = "/api/v1/sawmill/production-output/orders";
    private static final String FLOOR = "/api/v1/sawmill/machine-usage/floor";
    private static final String DESK = "/api/v1/sawmill/quality-grading/desk";

    @Test
    void outputGoesToStockAndIsInspected() throws Exception {
        signInAs("ADMIN");
        String species = jdbc.queryForObject("SELECT common_name FROM admin.species ORDER BY id LIMIT 1", String.class);
        long order = orderInProgress();
        String orderNo = jdbc.queryForObject("SELECT order_no FROM sawmill.processing_orders WHERE id = ?",
                String.class, order);
        String me = body(call(getJson(DESK)).andExpect(status().isOk()).andReturn()).get("currentInspector").asText();

        JsonNode floor = body(call(postJson(FLOOR + "/machines",
                Map.of("name", "Saw " + UUID.randomUUID(), "type", "Band saw", "status", "active")))
                .andExpect(status().isOk()).andReturn());
        long machine = floor.get("machines").get(floor.get("machines").size() - 1).get("id").asLong();
        Map<String, Object> start = Map.of("machineId", machine, "operator", me, "orderNo", orderNo);
        floor = body(call(postJson(FLOOR + "/sessions", start)).andExpect(status().isOk()).andReturn());
        call(postJson(FLOOR + "/sessions", start)).andExpect(status().isConflict());
        call(postJson(FLOOR + "/sessions/{id}/stop", Map.of(), floor.get("sessions").get(0).get("id").asLong()))
                .andExpect(status().isOk());
        call(postJson(FLOOR + "/downtime", Map.of("machineId", machine, "reason", "power-cut", "planned", false,
                "startAt", "2026-01-01T10:00:00Z", "endAt", "2026-01-01T09:00:00Z"))).andExpect(status().isBadRequest());

        JsonNode usage = body(call(getJson("/api/v1/sawmill/machine-usage/utilisation")).andExpect(status().isOk())
                .andReturn());
        assertThat(usage.get("machines").size()).isPositive();
        call(getJson("/api/v1/sawmill/machine-usage/utilisation?from=2026-02-01&to=2026-01-01"))
                .andExpect(status().isBadRequest());

        Map<String, Object> sheet = Map.of("machineId", machine,
                "lines", List.of(Map.of("species", species, "grade", "A", "size", "50x150x2000", "pieces", 10,
                        "volumeM3", 1.5)),
                "wastage", List.of(Map.of("type", "SAWDUST", "volumeM3", 0.5, "byProduct", false)));
        JsonNode saved = body(call(postJson(SHEETS + "/{id}/post", sheet, order)).andExpect(status().isOk()).andReturn());
        assertThat(saved.get("status").asText()).isEqualTo("SAVED");
        String batch = saved.get("batchNo").asText();
        assertThat(stock(batch)).isEqualTo(1.5);
        call(putJson(SHEETS + "/{id}", sheet, order)).andExpect(status().isConflict());

        JsonNode record = body(call(getJson(DESK)).andReturn()).get("records").get(0);
        assertThat(record.get("status").asText()).isEqualTo("PENDING");
        assertThat(record.get("batchNo").asText()).isEqualTo(batch);
        JsonNode passed = body(call(putJson(DESK, Map.of("inspectionNo", record.get("inspectionNo").asText(),
                "intent", "PASSED", "grade", "A", "inspector", me, "batchNo", batch,
                "inspectionDate", record.get("inspectionDate").asText()))).andExpect(status().isOk()).andReturn());
        assertThat(passed.get("status").asText()).isEqualTo("PASSED");

        call(postJson(SHEETS + "/{id}/reopen", Map.of("reason", "Pieces were counted wrongly"), order))
                .andExpect(status().isOk());
        assertThat(stock(batch)).isZero();
        call(postJson(SHEETS + "/{id}/post", sheet, order)).andExpect(status().isOk());
        assertThat(stock(batch)).isEqualTo(1.5);
    }

    private double stock(String batch) {
        return jdbc.queryForObject("SELECT COALESCE(sum(on_hand_m3), 0) FROM inventory.stock_items WHERE batch_no = ?",
                Double.class, batch);
    }

    /** An order with one received 2 m3 log already issued to it. */
    private long orderInProgress() {
        String key = UUID.randomUUID().toString();
        Long licence = jdbc.queryForObject(
                "INSERT INTO licence.company_licences (licence_no, status) VALUES (?, 'ACTIVE') RETURNING id",
                Long.class, "LIC-" + key);
        Long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, status) VALUES (?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "FP-" + key, licence);
        Long work = jdbc.queryForObject(
                "INSERT INTO felling.work_orders (wo_no, permit_id, status) VALUES (?, ?, 'COMPLETED') RETURNING id",
                Long.class, "WO-" + key, permit);
        Long tree = jdbc.queryForObject(
                "INSERT INTO felling.felled_trees (work_order_id, felled_on) VALUES (?, CURRENT_DATE) RETURNING id",
                Long.class, work);
        Long log = jdbc.queryForObject("""
                INSERT INTO felling.logs (log_no, felled_tree_id, length_m, small_end_cm, large_end_cm, mid_girth_cm,
                       volume_m3, status) VALUES (?, ?, 2.00, 40.0, 40.0, 125.7, 2.000, 'RECEIVED') RETURNING id
                """, Long.class, "LOG-" + key, tree);
        Long order = jdbc.queryForObject("""
                INSERT INTO sawmill.processing_orders (order_no, planned_date, status)
                VALUES (?, CURRENT_DATE, 'IN_PROGRESS') RETURNING id
                """, Long.class, "PO-" + key);
        jdbc.update("INSERT INTO sawmill.processing_inputs (order_id, log_id, volume_m3, allocated) VALUES (?, ?, 2.000, true)",
                order, log);
        return order;
    }
}
