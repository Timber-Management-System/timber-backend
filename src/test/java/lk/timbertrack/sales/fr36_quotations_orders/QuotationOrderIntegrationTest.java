package lk.timbertrack.sales.fr36_quotations_orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class QuotationOrderIntegrationTest extends ApiTestBase {

    private static final String QUOTATIONS = "/api/v1/sales/quotations";
    private static final String ORDERS = "/api/v1/sales/orders";

    private String tag;
    private Long customerId;
    private Long speciesId;
    private Long stockItemId;

    @BeforeEach
    void setUp() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        customerId = jdbc.queryForObject("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days, on_hold, contact_name, email, phone)
                VALUES (?, ?, 'Wholesaler', 1000000.00, 30, false, 'Nimal Perera', ?, '0771112233')
                RETURNING id
                """, Long.class, "CUS-" + tag, "Teak Traders " + tag, "nimal-" + tag.toLowerCase() + "@test.local");

        // Insert a dedicated species so existing seed stock_items do not interfere with stock checks
        speciesId = jdbc.queryForObject("""
                INSERT INTO admin.species (code, common_name)
                VALUES (?, ?)
                RETURNING id
                """, Long.class, "SP-" + tag, "Test Timber " + tag);

        stockItemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, on_hand_m3, reserved_m3)
                VALUES (?, 'SAWN_TIMBER', ?, 'Grade A', '2 × 4 in', 20.000, 2.000)
                RETURNING id
                """, Long.class, "STK-" + tag, speciesId);
    }

    @Test
    void fullQuotationApprovalConvertAndOrderConfirmationLifecycle() throws Exception {
        // 1. Unauthorized role cannot access quotations
        signInAs("FIELD_TEAM");
        call(getJson(QUOTATIONS)).andExpect(status().isForbidden());

        // 2. SALES officer creates a quotation (DRAFT, version = 0)
        signInAs("SALES");
        Map<String, Object> quotePayload = new LinkedHashMap<>();
        quotePayload.put("customerId", customerId);
        quotePayload.put("quoteDate", LocalDate.now().toString());
        quotePayload.put("validUntil", LocalDate.now().plusDays(14).toString());
        quotePayload.put("discountPct", new BigDecimal("10.00"));

        JsonNode createdQuote = body(call(postJson(QUOTATIONS, quotePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.version").value(0)));

        long quotationId = createdQuote.get("id").asLong();
        String quoteNo = createdQuote.get("quoteNo").asText();
        assertThat(quoteNo).startsWith("QT-");

        // 3. Add a quotation line -> recalculates totalLkr and bumps parent version to 1
        Map<String, Object> linePayload = new LinkedHashMap<>();
        linePayload.put("speciesId", speciesId);
        linePayload.put("grade", "Grade A");
        linePayload.put("size", "2 × 4 in");
        linePayload.put("quantityM3", new BigDecimal("5.000"));
        linePayload.put("unitPrice", new BigDecimal("50000.00"));

        call(postJson(QUOTATIONS + "/{id}/lines", linePayload, quotationId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lineTotal").value(250000.0));

        JsonNode afterLine = body(call(getJson(QUOTATIONS + "/{id}", quotationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1)));
        assertThat(new BigDecimal(afterLine.get("totalLkr").asText()))
                .isEqualByComparingTo("225000.00");

        // 4. Submit quotation for approval (DRAFT -> PENDING, version 1 -> 2)
        JsonNode submitted = body(call(postJson(QUOTATIONS + "/{id}/submit", Map.of("version", 1), quotationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.version").value(2)));

        // 5. SALES role without APPROVE permission gets 403 FORBIDDEN
        call(postJson(QUOTATIONS + "/{id}/approve", Map.of("version", submitted.get("version").asLong()), quotationId))
                .andExpect(status().isForbidden());

        // 6. Different approver (ADMIN) approves (PENDING -> APPROVED, version 2 -> 3)
        signInAs("ADMIN");
        JsonNode approved = body(call(postJson(QUOTATIONS + "/{id}/approve", Map.of("version", 2), quotationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.version").value(3)));

        // 7. Send to customer (APPROVED -> SENT, version 3 -> 4)
        signInAs("SALES");
        JsonNode sent = body(call(postJson(QUOTATIONS + "/{id}/send", Map.of("version", approved.get("version").asLong()), quotationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.version").value(4)));

        // 8. Convert quotation to Sales Order (SENT -> CONVERTED, version 4 -> 5)
        JsonNode converted = body(call(postJson(QUOTATIONS + "/{id}/convert", Map.of("version", sent.get("version").asLong()), quotationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONVERTED")));

        // Cannot convert an already converted quotation again -> 409 INVALID_STATUS
        call(postJson(QUOTATIONS + "/{id}/convert", Map.of("version", converted.get("version").asLong()), quotationId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // 9. Locate the newly created Sales Order (DRAFT)
        JsonNode ordersPage = body(call(getJson(ORDERS + "?quotationId=" + quotationId))
                .andExpect(status().isOk()));
        assertThat(ordersPage.get("items")).hasSize(1);
        JsonNode orderNode = ordersPage.get("items").get(0);
        long orderId = orderNode.get("id").asLong();
        long orderVersion = orderNode.get("version").asLong();
        assertThat(orderNode.get("status").asText()).isEqualTo("DRAFT");
        assertThat(new BigDecimal(orderNode.get("amountLkr").asText()))
                .isEqualByComparingTo("225000.00");

        // Verify sales order line was copied from quotation line
        call(getJson(ORDERS + "/{id}/lines", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].speciesId").value(speciesId))
                .andExpect(jsonPath("$[0].quantityM3").value(5.0));

        // 10. Confirm Sales Order -> BR-08 credit check & BR-05 stock reservation (DRAFT -> CONFIRMED)
        JsonNode confirmedOrder = body(call(postJson(ORDERS + "/{id}/confirm", Map.of("version", orderVersion), orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED")));

        // Verify inventory.stock_items.reserved_m3 increased from 2.000 to 7.000
        BigDecimal reservedAfterConfirm = jdbc.queryForObject(
                "SELECT reserved_m3 FROM inventory.stock_items WHERE id = ?",
                BigDecimal.class,
                stockItemId);
        assertThat(reservedAfterConfirm).isEqualByComparingTo("7.000");

        // Verify active stock_reservations row exists
        Integer activeResCount = jdbc.queryForObject(
                "SELECT count(*) FROM inventory.stock_reservations WHERE reference_type = 'SALES_ORDER' AND reference_id = ? AND status = 'ACTIVE'",
                Integer.class,
                orderId);
        assertThat(activeResCount).isEqualTo(1);

        // 11. Cancel Sales Order with reason (requires CUSTOMERS_SALES:APPROVE) -> releases reserved stock
        signInAs("ADMIN");
        Map<String, Object> cancelPayload = Map.of(
                "version", confirmedOrder.get("version").asLong(),
                "reason", "Customer postponed construction schedule");

        call(postJson(ORDERS + "/{id}/cancel", cancelPayload, orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Customer postponed construction schedule"));

        // Verify reserved_m3 returned to 2.000
        BigDecimal reservedAfterCancel = jdbc.queryForObject(
                "SELECT reserved_m3 FROM inventory.stock_items WHERE id = ?",
                BigDecimal.class,
                stockItemId);
        assertThat(reservedAfterCancel).isEqualByComparingTo("2.000");

        // 12. BR-07 Maker-Checker: creator cannot approve their own submitted quotation -> 403 SELF_APPROVAL_NOT_ALLOWED
        JsonNode selfQuote = body(call(postJson(QUOTATIONS, Map.of(
                "customerId", customerId,
                "quoteDate", LocalDate.now().toString())))
                .andExpect(status().isCreated()));
        long selfQuoteId = selfQuote.get("id").asLong();

        call(postJson(QUOTATIONS + "/{id}/submit", Map.of("version", 0), selfQuoteId))
                .andExpect(status().isOk());

        call(postJson(QUOTATIONS + "/{id}/approve", Map.of("version", 1), selfQuoteId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // 13. BR-09: DELETE endpoints are blocked on both quotations and orders
        call(delete(QUOTATIONS + "/{id}", quotationId).with(csrf()))
                .andExpect(status().isMethodNotAllowed());
        call(delete(ORDERS + "/{id}", orderId).with(csrf()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void confirmOrderBlocksWhenCreditHoldOrInsufficientStock() throws Exception {
        signInAs("SALES");

        // Create a draft Sales Order for 10.000 m3 (version = 0)
        Map<String, Object> orderPayload = new LinkedHashMap<>();
        orderPayload.put("customerId", customerId);
        orderPayload.put("orderDate", LocalDate.now().toString());
        JsonNode createdOrder = body(call(postJson(ORDERS, orderPayload))
                .andExpect(status().isCreated()));
        long orderId = createdOrder.get("id").asLong();

        Map<String, Object> linePayload = new LinkedHashMap<>();
        linePayload.put("speciesId", speciesId);
        linePayload.put("grade", "Grade A");
        linePayload.put("size", "2 × 4 in");
        linePayload.put("quantityM3", new BigDecimal("10.000"));
        linePayload.put("unitPrice", new BigDecimal("45000.00"));

        // Adding line recalculates order amountLkr and bumps order version from 0 -> 1
        call(postJson(ORDERS + "/{id}/lines", linePayload, orderId))
                .andExpect(status().isCreated());

        // Put customer ON HOLD -> BR-08 must reject confirm with CREDIT_HOLD
        jdbc.update("UPDATE sales.customers SET on_hold = true, hold_reason = 'Overdue balance' WHERE id = ?", customerId);

        call(postJson(ORDERS + "/{id}/confirm", Map.of("version", 1), orderId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CREDIT_HOLD"));

        // Release hold, but reduce available stock below 10.000 m3 (on_hand = 5, reserved = 2 -> free = 3)
        jdbc.update("UPDATE sales.customers SET on_hold = false WHERE id = ?", customerId);
        jdbc.update("UPDATE inventory.stock_items SET on_hand_m3 = 5.000 WHERE id = ?", stockItemId);

        // BR-05 must reject confirm with STOCK_INSUFFICIENT
        call(postJson(ORDERS + "/{id}/confirm", Map.of("version", 1), orderId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("STOCK_INSUFFICIENT"));

        // Optimistic locking check on update
        call(put(ORDERS + "/{id}", orderId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\": 99}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }
}
