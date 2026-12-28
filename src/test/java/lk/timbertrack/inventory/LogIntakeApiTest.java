package lk.timbertrack.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** A confirmed receipt (FR-24) becomes yard stock that the sawmill (FR-25) can process. */
class LogIntakeApiTest extends ApiTestBase {

    private static final String RECEIVING = "/api/v1/sawmill/log-receiving";
    private static final String INTAKE = "/api/v1/inventory/log-intake/{id}";

    @Test
    void addsReceivedLogsToStockOnce() throws Exception {
        signInAs("ADMIN");
        Fixture fixture = arrivedDelivery();
        long receiptId = body(call(postJson(RECEIVING,
                "{\"tripId\":" + fixture.tripId() + ",\"yardLocationId\":" + fixture.yardId() + "}"))
                .andExpect(status().isCreated())).get("id").asLong();
        call(postJson(RECEIVING + "/{id}/lines", "{\"logId\":" + fixture.logId() + "}", receiptId))
                .andExpect(status().isCreated());

        // Nothing can be stocked before the physical check is confirmed.
        call(postJson(INTAKE, null, receiptId)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        long version = body(call(getJson(RECEIVING + "/{id}", receiptId))).get("version").asLong();
        call(postJson(RECEIVING + "/{id}/confirm", "{\"version\":" + version + "}", receiptId))
                .andExpect(status().isOk());
        call(getJson(INTAKE, receiptId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.logs").value(1))
                .andExpect(jsonPath("$.inStock").value(0));

        for (int attempt = 0; attempt < 2; attempt++) {
            call(postJson(INTAKE, null, receiptId)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.inStock").value(1));
        }

        assertEquals("RECEIVED", jdbc.queryForObject("SELECT status FROM felling.logs WHERE id = ?", String.class,
                fixture.logId()));
        assertEquals(1, jdbc.queryForObject("""
                SELECT count(*) FROM inventory.stock_items
                 WHERE log_id = ? AND status = 'AVAILABLE' AND location_id = ? AND on_hand_qty = 1
                """, Integer.class, fixture.logId(), fixture.yardId()));
        assertEquals(new BigDecimal("0.251"), jdbc.queryForObject(
                "SELECT on_hand_m3 FROM inventory.stock_items WHERE log_id = ?", BigDecimal.class, fixture.logId()));
        assertEquals(1, jdbc.queryForObject("""
                SELECT count(*) FROM inventory.stock_movements
                 WHERE reference_type = 'LOG_RECEIPT' AND reference_id = ? AND type = 'RECEIVE' AND status = 'POSTED'
                """, Integer.class, receiptId));
    }

    @Test
    void viewersCannotPost() throws Exception {
        signInAs("AUDITOR");
        call(postJson(INTAKE, null, 1)).andExpect(status().isForbidden());
    }

    private Fixture arrivedDelivery() {
        String key = UUID.randomUUID().toString();
        Long licence = insert("INSERT INTO licence.company_licences (licence_no, status) VALUES (?, 'ACTIVE') RETURNING id",
                "LIC-" + key);
        Long permit = insert(
                "INSERT INTO licence.felling_permits (permit_no, licence_id, status) VALUES (?, ?, 'ACTIVE') RETURNING id",
                "FP-" + key, licence);
        Long work = insert(
                "INSERT INTO felling.work_orders (wo_no, permit_id, status) VALUES (?, ?, 'COMPLETED') RETURNING id",
                "WO-" + key, permit);
        Long tree = insert(
                "INSERT INTO felling.felled_trees (work_order_id, felled_on) VALUES (?, CURRENT_DATE) RETURNING id", work);
        Long log = insert("""
                INSERT INTO felling.logs (log_no, felled_tree_id, length_m, small_end_cm, large_end_cm,
                                          mid_girth_cm, volume_m3, status)
                VALUES (?, ?, 2.00, 40.0, 40.0, 125.7, 0.251, 'IN_TRANSIT') RETURNING id
                """, "LOG-" + key, tree);
        Long trip = insert(
                "INSERT INTO transport.trips (trip_no, status, arrived_at) VALUES (?, 'DELIVERED', now()) RETURNING id",
                "TRP-" + key);
        jdbc.update("INSERT INTO transport.trip_logs (trip_id, log_id, volume_m3) VALUES (?, ?, 0.251)", trip, log);
        Long yard = insert("SELECT id FROM inventory.locations WHERE code = 'YARD-01'");
        return new Fixture(trip, log, yard);
    }

    private Long insert(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private record Fixture(long tripId, long logId, long yardId) {
    }
}
