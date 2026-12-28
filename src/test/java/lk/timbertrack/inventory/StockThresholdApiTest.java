package lk.timbertrack.inventory;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** FR-32: a saved minimum level puts an item on the low-stock alerts. */
class StockThresholdApiTest extends ApiTestBase {

    private static final String THRESHOLD = "/api/v1/inventory/stock-take/thresholds/{id}";

    @Test
    void savedThresholdRaisesALowStockAlert() throws Exception {
        signInAs("YARD_MANAGER");
        String code = "LOW-" + UUID.randomUUID().toString().substring(0, 8);
        Long id = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, on_hand_m3, status)
                VALUES (?, 'SAWN', 2.000, 'AVAILABLE') RETURNING id
                """, Long.class, code);

        call(putJson(THRESHOLD, "{\"minThresholdM3\":5}", id)).andExpect(status().isNoContent());

        call(getJson("/api/v1/inventory/stock-take/alerts")).andExpect(status().isOk())
                .andExpect(jsonPath("$.lowStockItems[?(@.itemCode == '" + code + "')].deficitM3").value(3.0));
        call(putJson(THRESHOLD, "{\"minThresholdM3\":-1}", id)).andExpect(status().isBadRequest());
        call(putJson(THRESHOLD, "{\"minThresholdM3\":1}", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void viewersCannotSetThresholds() throws Exception {
        signInAs("AUDITOR");
        call(putJson(THRESHOLD, "{\"minThresholdM3\":5}", 1)).andExpect(status().isForbidden());
    }
}
