package lk.timbertrack.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** FR-37/38: approve a price, then send and deliver a confirmed order out of its reserved stock. */
class SalesPagesFlowTest extends ApiTestBase {

    private static final String PRICES = "/api/v1/sales/price-lists";
    private static final String DESK = "/api/v1/sales/dispatches/desk";

    @Test
    void pricesAreApprovedAndReplacedNotEdited() throws Exception {
        signInAs("ADMIN");
        long species = species();
        String size = "S-" + UUID.randomUUID();
        long first = approvedPrice(species, size, 1000);
        call(putJson(PRICES + "/{id}", Map.of("pricePerM3", 1200, "version", version(first)), first))
                .andExpect(status().isConflict());
        long second = approvedPrice(species, size, 1100);
        assertThat(priceStatus(first)).isEqualTo("RETIRED");
        assertThat(priceStatus(second)).isEqualTo("APPROVED");
        signInAs("ADMIN");
        call(postJson(PRICES + "/{id}/retire", Map.of("version", version(second)), second)).andExpect(status().isOk());
        assertThat(priceStatus(second)).isEqualTo("RETIRED");
        call(postJson(PRICES, Map.of("speciesId", species, "grade", "A", "size", size, "pricePerM3", 0,
                "effectiveFrom", "2026-01-01"))).andExpect(status().isBadRequest());
    }

    @Test
    void sendingTakesTheReservedStockOnce() throws Exception {
        signInAs("ADMIN");
        String key = UUID.randomUUID().toString();
        long item = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, on_hand_m3, on_hand_qty,
                       reserved_m3, status) VALUES (?, 'SAWN', ?, 'A', ?, 10, 100, 4, 'AVAILABLE') RETURNING id
                """, Long.class, "FT-" + key, species(), key);
        long customer = jdbc.queryForObject(
                "INSERT INTO sales.customers (customer_code, name) VALUES (?, 'Buyer') RETURNING id", Long.class,
                "C-" + key);
        long order = jdbc.queryForObject("""
                INSERT INTO sales.sales_orders (order_no, customer_id, status) VALUES (?, ?, 'CONFIRMED') RETURNING id
                """, Long.class, "SO-" + key, customer);
        long line = jdbc.queryForObject("""
                INSERT INTO sales.sales_order_lines (order_id, species_id, grade, size, quantity_m3, unit_price)
                VALUES (?, ?, 'A', ?, 4, 50000) RETURNING id
                """, Long.class, order, species(), key);
        jdbc.update("""
                INSERT INTO inventory.stock_reservations (item_id, reference_type, reference_id, reserved_m3, status)
                VALUES (?, 'SALES_ORDER', ?, 4, 'ACTIVE')
                """, item, order);

        call(putJson(DESK, delivery(order, line, 5, "PLANNED", ""))).andExpect(status().isBadRequest());
        call(putJson(DESK, delivery(order, line, 3, "PLANNED", ""))).andExpect(status().isOk());
        assertThat(onHand(item)).isEqualTo(10);
        JsonNode sent = body(call(putJson(DESK, delivery(order, line, 3, "DISPATCHED", "")))
                .andExpect(status().isOk()).andReturn());
        assertThat(sent.get("status").asText()).isEqualTo("DISPATCHED");
        assertThat(onHand(item)).isEqualTo(7);
        call(putJson(DESK, delivery(order, line, 3, "DISPATCHED", ""))).andExpect(status().isConflict());
        call(putJson(DESK, delivery(order, line, 3, "DELIVERED", ""))).andExpect(status().isBadRequest());
        call(putJson(DESK, delivery(order, line, 3, "DELIVERED", "Store keeper"))).andExpect(status().isOk());

        // The rest goes on a second delivery and closes the order.
        call(putJson(DESK, delivery(order, line, 1, "DISPATCHED", ""))).andExpect(status().isOk());
        assertThat(onHand(item)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT status FROM sales.sales_orders WHERE id = ?", String.class, order))
                .isEqualTo("DISPATCHED");
        call(getJson(DESK)).andExpect(status().isOk());
    }

    private Map<String, Object> delivery(long order, long line, int quantity, String status, String receivedBy) {
        return Map.of("orderId", order, "deliveryDate", "2026-01-05", "status", status, "receivedBy", receivedBy,
                "lines", List.of(Map.of("lineId", line, "quantityM3", quantity)));
    }

    private long approvedPrice(long species, String size, int price) throws Exception {
        signInAs("ADMIN");
        long id = body(call(postJson(PRICES, Map.of("speciesId", species, "grade", "A", "size", size,
                "pricePerM3", price, "effectiveFrom", "2026-01-01"))).andExpect(status().isCreated()).andReturn())
                .get("id").asLong();
        call(postJson(PRICES + "/{id}/submit", Map.of("version", version(id)), id)).andExpect(status().isOk());
        signInAs("ADMIN");
        call(postJson(PRICES + "/{id}/approve", Map.of("version", version(id)), id)).andExpect(status().isOk());
        return id;
    }

    private long species() {
        return jdbc.queryForObject("SELECT id FROM admin.species ORDER BY id LIMIT 1", Long.class);
    }

    private long version(long price) {
        return jdbc.queryForObject("SELECT version FROM sales.price_lists WHERE id = ?", Long.class, price);
    }

    private String priceStatus(long price) {
        return jdbc.queryForObject("SELECT status FROM sales.price_lists WHERE id = ?", String.class, price);
    }

    private double onHand(long item) {
        return jdbc.queryForObject("SELECT on_hand_m3 FROM inventory.stock_items WHERE id = ?", Double.class, item);
    }
}
