package lk.timbertrack.procurement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class SupplierOrderFlowTest extends ApiTestBase {

    @Test
    void supplierCodeAndOrderTotalAreFilledByTheServer() throws Exception {
        signInAs("ADMIN");
        JsonNode supplier = body(call(postJson("/api/v1/procurement/suppliers", "{\"name\":\"Hill Country Timber\"}"))
                .andExpect(status().isCreated()));
        assertThat(supplier.get("supplierCode").asText()).startsWith("SUP-");

        JsonNode order = body(call(postJson("/api/v1/procurement/purchase-orders",
                "{\"supplierId\":" + supplier.get("id").asLong() + ",\"orderDate\":\"2026-12-01\"}"))
                .andExpect(status().isCreated()));
        String orderUrl = "/api/v1/procurement/purchase-orders/" + order.get("id").asLong();
        call(postJson(orderUrl + "/lines", "{\"description\":\"Teak\",\"quantity\":2.5,\"unit\":\"m3\",\"unitPrice\":1000}"))
                .andExpect(status().isCreated());
        call(postJson(orderUrl + "/lines", "{\"description\":\"Jak\",\"quantity\":1,\"unitPrice\":500.50}"))
                .andExpect(status().isCreated());

        JsonNode totalled = body(call(getJson(orderUrl)).andExpect(status().isOk()));
        assertThat(totalled.get("totalLkr").decimalValue()).isEqualByComparingTo("3000.50");

        call(postJson(orderUrl + "/cancel",
                "{\"version\":" + totalled.get("version").asLong() + ",\"reason\":\"No longer needed\"}"))
                .andExpect(status().isOk());
        call(postJson(orderUrl + "/lines", "{\"description\":\"Late\",\"quantity\":1,\"unitPrice\":1}"))
                .andExpect(status().isConflict());
    }
}
