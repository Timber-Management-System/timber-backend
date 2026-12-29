package lk.timbertrack.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** FR-29/30/31: add stock, move it, reserve it, and approve an adjustment. */
class StockPagesFlowTest extends ApiTestBase {

    private static final String LINES = "/api/v1/inventory/stock-lines";
    private static final String LEDGER = "/api/v1/inventory/stock-ledger";
    private static final String HOLDS = "/api/v1/inventory/stock-holds";
    private static final String ADJUSTMENTS = "/api/v1/inventory/stock-movements/adjustments";

    @Test
    void stockChangesOnlyThroughMovementsAndApprovals() throws Exception {
        signInAs("ADMIN");
        String species = jdbc.queryForObject("SELECT common_name FROM admin.species ORDER BY id LIMIT 1", String.class);
        JsonNode line = body(call(postJson(LINES, Map.of("itemType", "SAWN", "species", species, "grade", "A",
                "size", "50x150x3000", "location", "Rack 90", "quantityM3", 10))).andExpect(status().isCreated()).andReturn());
        long id = line.get("id").asLong();
        assertThat(line.get("onHandM3").asDouble()).isEqualTo(10);

        record(Map.of("itemId", id, "type", "ISSUE", "quantityM3", 2), "POSTED");
        call(postJson(HOLDS, Map.of("itemId", id, "quantityM3", 5, "reference", "SO-1"))).andExpect(status().isNoContent());
        record(Map.of("itemId", id, "type", "ISSUE", "quantityM3", 4), "BLOCKED");
        assertThat(onHand(id)).isEqualTo(8);

        long hold = jdbc.queryForObject("SELECT id FROM inventory.stock_reservations WHERE item_id = ?", Long.class, id);
        call(postJson(HOLDS + "/{id}/release", Map.of("quantityM3", 5), hold)).andExpect(status().isNoContent());

        JsonNode scrap = record(Map.of("itemId", id, "type", "SCRAP", "quantityM3", 1, "reason", "Water damage"), "PENDING");
        assertThat(onHand(id)).isEqualTo(8);
        signInAs("ADMIN");
        call(postJson(ADJUSTMENTS + "/{id}/approve", Map.of("version", scrap.get("version").asLong()),
                scrap.get("adjustmentId").asLong())).andExpect(status().isOk());
        assertThat(onHand(id)).isEqualTo(7);

        record(Map.of("itemId", id, "type", "TRANSFER", "quantityM3", 3, "toLocation", "Rack 91"), "POSTED");
        assertThat(onHand(id)).isEqualTo(4);
        assertThat(body(call(getJson(LEDGER)).andExpect(status().isOk()).andReturn()).size()).isGreaterThanOrEqualTo(5);
    }

    private JsonNode record(Map<String, Object> input, String expected) throws Exception {
        JsonNode entry = body(call(postJson(LEDGER, input)).andExpect(status().isOk()).andReturn());
        assertThat(entry.get("status").asText()).isEqualTo(expected);
        return entry;
    }

    private double onHand(long id) {
        return jdbc.queryForObject("SELECT on_hand_m3 FROM inventory.stock_items WHERE id = ?", Double.class, id);
    }
}
