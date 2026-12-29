package lk.timbertrack.procurement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class GoodsReceivedFlowTest extends ApiTestBase {

    private static final String ORDERS = "/api/v1/procurement/purchase-orders";
    private static final String NOTES = "/api/v1/procurement/goods-received";

    @Test
    void postingAReceiptAddsStockCompletesTheOrderAndAllowsPayment() throws Exception {
        Long item = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, on_hand_m3, status) VALUES (?, 1, 'AVAILABLE') RETURNING id
                """, Long.class, "GRN-" + UUID.randomUUID());
        signInAs("ADMIN");
        long supplier = body(call(postJson("/api/v1/procurement/suppliers", "{\"name\":\"Receipt supplier\"}"))
                .andExpect(status().isCreated())).get("id").asLong();
        long order = body(call(postJson(ORDERS, "{\"supplierId\":" + supplier + "}")).andExpect(status().isCreated()))
                .get("id").asLong();
        long line = body(call(postJson(ORDERS + "/" + order + "/lines",
                "{\"description\":\"Teak\",\"quantity\":5,\"unitPrice\":100,\"stockItemId\":" + item + "}"))
                .andExpect(status().isCreated())).get("id").asLong();

        call(postJson(NOTES, "{\"poId\":" + order + "}")).andExpect(status().isBadRequest());
        long version = body(call(getJson(ORDERS + "/" + order))).get("version").asLong();
        call(postJson(ORDERS + "/" + order + "/submit", "{\"version\":" + version + "}")).andExpect(status().isOk());
        signInAs("ADMIN");
        call(postJson(ORDERS + "/" + order + "/approve", "{\"version\":" + (version + 1) + "}"))
                .andExpect(status().isOk());

        long tooMuch = note(order, line, "6");
        call(postJson(NOTES + "/" + tooMuch + "/post", "{\"version\":0}")).andExpect(status().isBadRequest());

        long partial = note(order, line, "2");
        call(postJson(NOTES + "/" + partial + "/post", "{\"version\":0}")).andExpect(status().isOk());
        assertThat(body(call(getJson(ORDERS + "/" + order))).get("status").asText()).isEqualTo("APPROVED");
        long rest = note(order, line, "3");
        call(postJson(NOTES + "/" + rest + "/post", "{\"version\":0}")).andExpect(status().isOk());

        assertThat(body(call(getJson(ORDERS + "/" + order))).get("status").asText()).isEqualTo("COMPLETED");
        assertThat(jdbc.queryForObject("SELECT on_hand_m3 FROM inventory.stock_items WHERE id = ?",
                java.math.BigDecimal.class, item)).isEqualByComparingTo("6");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inventory.stock_movements WHERE item_id = ?",
                Integer.class, item)).isEqualTo(2);

        JsonNode register = body(call(getJson("/api/v1/procurement/goods-received-register/" + rest))
                .andExpect(status().isOk()));
        assertThat(register.get("supplierName").asText()).isEqualTo("Receipt supplier");
        assertThat(register.get("items").get(0).get("name").asText()).isEqualTo("Teak");
        call(getJson("/api/v1/procurement/goods-received-register")).andExpect(status().isOk());

        JsonNode payment = body(call(postJson("/api/v1/procurement/supplier-payments", "{\"supplierId\":" + supplier
                + ",\"poId\":" + order + ",\"paidOn\":\"2026-12-01\",\"amount\":500,\"method\":\"Cheque\","
                + "\"status\":\"PENDING\"}")).andExpect(status().isCreated()));
        assertThat(payment.get("supplierName").asText()).isEqualTo("Receipt supplier");
        String paid = "/api/v1/procurement/supplier-payments/" + payment.get("id").asLong() + "/mark-paid";
        call(postJson(paid, "{\"version\":0}")).andExpect(status().isOk());
        call(postJson(paid, "{\"version\":1}")).andExpect(status().isConflict());
    }

    private long note(long order, long line, String quantity) throws Exception {
        long id = body(call(postJson(NOTES, "{\"poId\":" + order + ",\"deliveryRef\":\"DN-1\"}"))
                .andExpect(status().isCreated())).get("id").asLong();
        call(postJson(NOTES + "/" + id + "/lines", "{\"poLineId\":" + line + ",\"qtyReceived\":" + quantity + "}"))
                .andExpect(status().isCreated());
        return id;
    }
}
