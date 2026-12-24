package lk.timbertrack.reporting.wr03_search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** The former "not built yet" endpoints of FR-17, 29, 30, 31, 34, 38, 46 and WR-03. */
class RemainingEndpointsIntegrationTest extends ApiTestBase {

    @Test
    void stockSummaryByLocationTransferAndSnapshot() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        signInAs("ADMIN");
        long from = location("A" + tag);
        long to = location("B" + tag);
        long item = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, location_id, on_hand_m3, unit_cost, status)
                VALUES (?, 'SAWN', ?, 10, 100, 'AVAILABLE') RETURNING id
                """, Long.class, "IT-" + tag, from);

        call(postJson("/api/v1/inventory/stock-movements/transfer",
                Map.of("itemId", item, "toLocationId", to, "quantityM3", 4, "reason", "Move"))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT on_hand_m3 FROM inventory.stock_items WHERE id = ?", BigDecimal.class, item))
                .isEqualByComparingTo("6");
        call(postJson("/api/v1/inventory/stock-movements/transfer",
                Map.of("itemId", item, "toLocationId", to, "quantityM3", 7, "reason", "Too much")))
                .andExpect(status().isUnprocessableEntity());

        call(getJson("/api/v1/inventory/stock-overview/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total.items").isNumber());
        call(getJson("/api/v1/inventory/stock-by-location")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'B" + tag + "')].onHandM3").value(hasItem(4.0)));
        call(postJson("/api/v1/inventory/stock-valuation/snapshots", Map.of())).andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isNumber());
        call(postJson("/api/v1/inventory/stock-valuation/snapshots", Map.of())).andExpect(status().isOk());
    }

    @Test
    void costingSearchAndMissingPdfRecords() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        signInAs("ADMIN");
        jdbc.update("INSERT INTO sales.customers (customer_code, name) VALUES (?, ?)", "C-" + tag, "Lumber " + tag);

        call(getJson("/api/v1/finance/costing")).andExpect(status().isOk());
        call(getJson("/api/v1/search?q={q}", tag)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("CUSTOMER"));
        call(getJson("/api/v1/felling/logs/{id}/label", 999999999)).andExpect(status().isNotFound());
        call(getJson("/api/v1/sales/dispatches/{id}/note", 999999999)).andExpect(status().isNotFound());

        long order = jdbc.queryForObject("""
                INSERT INTO sales.sales_orders (order_no, customer_id)
                SELECT ?, id FROM sales.customers WHERE customer_code = ? RETURNING id
                """, Long.class, "SO-" + tag, "C-" + tag);
        long dispatch = jdbc.queryForObject("INSERT INTO sales.dispatches (dispatch_no, order_id) VALUES (?, ?) RETURNING id",
                Long.class, "DSP-" + tag, order);
        call(getJson("/api/v1/sales/dispatches/{id}/note", dispatch)).andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));

        signInAs("TRANSPORT");
        call(getJson("/api/v1/finance/costing")).andExpect(status().isForbidden());
    }

    private long location(String code) {
        return jdbc.queryForObject("INSERT INTO inventory.locations (code, name, type) VALUES (?, ?, 'YARD') RETURNING id",
                Long.class, code, "Location " + code);
    }
}
