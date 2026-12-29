package lk.timbertrack.procurement;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

/** FR-44: an order needs a line before it is submitted, and its delivery date cannot precede the order. */
class ProcurementRulesTest extends ApiTestBase {

    private static final String SUPPLIERS = "/api/v1/procurement/suppliers";
    private static final String ORDERS = "/api/v1/procurement/purchase-orders";

    @Test
    void emptyOrdersAndImpossibleDatesAreRefused() throws Exception {
        signInAs("ADMIN");
        JsonNode supplier = body(call(postJson(SUPPLIERS, Map.of("name", "Rules Timber"))).andExpect(status().isCreated())
                .andReturn());
        long supplierId = supplier.get("id").asLong();

        call(postJson(ORDERS, Map.of("supplierId", supplierId, "orderDate", "2026-02-10", "expectedDate", "2026-02-01")))
                .andExpect(status().isBadRequest());

        JsonNode order = body(call(postJson(ORDERS, Map.of("supplierId", supplierId))).andExpect(status().isCreated())
                .andReturn());
        call(postJson(ORDERS + "/{id}/submit", Map.of("version", order.get("version").asLong()), order.get("id").asLong()))
                .andExpect(status().isBadRequest());
    }
}
