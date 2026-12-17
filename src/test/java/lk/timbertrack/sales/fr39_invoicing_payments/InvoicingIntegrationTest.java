package lk.timbertrack.sales.fr39_invoicing_payments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvoicingIntegrationTest extends ApiTestBase {

    private static final String INVOICES = "/api/v1/sales/invoices";
    private static final String PAYMENTS = "/api/v1/sales/payments";
    private static final String LEDGER = "/api/v1/sales/ledger";

    private String tag;
    private String customer;
    private String readyOrder;
    private String confirmedOrder;
    private LocalDate today;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        today = CompanyClock.today();
        customer = "CUS-" + tag;
        jdbc.update("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days, contact_name, email, phone)
                VALUES (?, ?, 'Wholesale', 1000000, 45, 'Nimal Perera', ?, '0771234567')
                """, customer, "Lanka Timber " + tag, "buyer-" + tag.toLowerCase() + "@test.local");
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false)", "TK" + tag, "Teak " + tag);
        readyOrder = order("READY");
        confirmedOrder = order("CONFIRMED");
    }

    @Test
    void invoiceAnOrderAndPayItWithAChequeAndCash() throws Exception {
        signInAs("ACCOUNTANT");
        call(getJson(INVOICES + "/vat-rate")).andExpect(status().isOk()).andExpect(jsonPath("$.vatRatePct").value(18));

        call(postJson(INVOICES, invoice(confirmedOrder, today, false))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_READY")).andExpect(jsonPath("$.details.field").value("orderRef"));

        // 2.5 m³ at 100 000 = 250 000 + 18 % VAT = 295 000, due after the customer's 45 days.
        JsonNode draft = body(call(postJson(INVOICES, invoice(readyOrder, today.minusDays(1), false))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT")).andExpect(jsonPath("$.customerCode").value(customer))
                .andExpect(jsonPath("$.orderRef").value(readyOrder)).andExpect(jsonPath("$.taxRate").value(18))
                .andExpect(jsonPath("$.dueDate").value(today.minusDays(1).plusDays(45).toString()))
                .andExpect(jsonPath("$.lines[0].species").value("Teak " + tag)));
        String id = draft.get("id").asText();
        assertThat(draft.get("number").asText()).matches("INV-\\d{4}-\\d{6}");
        assertThat(jdbc.queryForObject("SELECT total FROM sales.invoices WHERE id = ?", BigDecimal.class, Long.parseLong(id)))
                .isEqualByComparingTo("295000");
        call(postJson(INVOICES, invoice(readyOrder, today, false))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_INVOICED"));

        call(postJson(INVOICES + "/{id}/issue", Map.of(), id)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ISSUED"))
                .andExpect(jsonPath("$.issueDate").value(today.toString()))
                .andExpect(jsonPath("$.dueDate").value(today.plusDays(45).toString()));
        call(postJson(INVOICES + "/{id}/issue", Map.of(), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        JsonNode ledger = body(call(getJson(LEDGER)).andExpect(status().isOk()));
        assertThat(find(ledger.get("orders"), "ref", readyOrder).get("invoiceId").asText()).isEqualTo(id);
        assertThat(find(ledger.get("customers"), "code", customer).get("paymentTermsDays").asInt()).isEqualTo(45);
        assertThat(find(ledger.get("orders"), "ref", readyOrder).get("summary").asText()).contains("Teak " + tag, "Grade A");

        // Payments: a reference unless cash; never more than the payment or than the invoice still owes.
        call(postJson(PAYMENTS, payment("BANK_TRANSFER", null, "295000", id, "295000"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REFERENCE_REQUIRED"));
        call(postJson(PAYMENTS, payment("CASH", null, "100", id, "200"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OVER_ALLOCATED"));
        call(postJson(PAYMENTS, payment("CASH", null, "300000", id, "300000"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ALLOCATION_EXCEEDS_BALANCE"));

        String cheque = body(call(postJson(PAYMENTS, payment("CHEQUE", "CHQ-" + tag, "200000", id, "200000")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING_CLEARANCE"))
                .andExpect(jsonPath("$.allocations[0].invoiceId").value(id))).get("id").asText();
        // The cheque has not cleared yet, but it already holds 200 000 of the balance.
        call(postJson(PAYMENTS, payment("CASH", null, "100000", id, "100000"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ALLOCATION_EXCEEDS_BALANCE"));
        assertThat(paidTotal(id)).isEqualByComparingTo("0");

        // A sales officer records payments but does not clear cheques.
        signInAs("SALES");
        call(postJson(PAYMENTS + "/{id}/clear", Map.of(), cheque)).andExpect(status().isForbidden());
        signInAs("ACCOUNTANT");
        call(postJson(PAYMENTS + "/{id}/clear", Map.of(), cheque)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLEARED"));
        call(postJson(PAYMENTS + "/{id}/bounce", Map.of(), cheque)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_EDITABLE"));
        assertThat(paidTotal(id)).isEqualByComparingTo("200000");

        // 100 000 cash: 95 000 settles the invoice, 5 000 stays on the customer's account.
        call(postJson(PAYMENTS, payment("CASH", null, "100000", id, "95000"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CLEARED"));
        assertThat(paidTotal(id)).isEqualByComparingTo("295000");
        assertThat(jdbc.queryForObject("SELECT unallocated FROM sales.payments WHERE customer_id = (SELECT id FROM sales.customers "
                + "WHERE customer_code = ?) AND method = 'CASH'", BigDecimal.class, customer)).isEqualByComparingTo("5000");

        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "Raised against the wrong order"), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HAS_PAYMENTS"));
    }

    @Test
    void voidNeedsAReasonAndABouncedChequeLeavesTheInvoiceOpen() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson(LEDGER)).andExpect(status().isForbidden());

        signInAs("SALES");
        call(postJson(INVOICES, invoice(null, today.plusDays(1), false))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT")).andExpect(jsonPath("$.details.field").value("issueDate"));
        Map<String, Object> unknown = new LinkedHashMap<>(invoice(null, today, false));
        unknown.put("customerCode", "NOBODY-" + tag);
        call(postJson(INVOICES, unknown)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_CUSTOMER"));

        String id = body(call(postJson(INVOICES, invoice(readyOrder, today, true))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ISSUED"))).get("id").asText();
        String cheque = body(call(postJson(PAYMENTS, payment("CHEQUE", "CHQ-" + tag, "295000", id, "295000")))
                .andExpect(status().isCreated())).get("id").asText();

        // Voiding needs INVOICES_PAYMENTS:APPROVE (accountants), a real reason, and no live payments.
        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "Wrong order selected"), id)).andExpect(status().isForbidden());
        signInAs("ACCOUNTANT");
        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "Wrong order selected"), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HAS_PAYMENTS"));
        call(postJson(PAYMENTS + "/{id}/bounce", Map.of(), cheque)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("BOUNCED"));
        assertThat(paidTotal(id)).isEqualByComparingTo("0");

        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "too short"), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "Wrong order selected"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOID")).andExpect(jsonPath("$.voidReason").value("Wrong order selected"));
        call(postJson(INVOICES + "/{id}/void", Map.of("reason", "Wrong order selected"), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        // The void freed the order, so it can be invoiced again; a void invoice takes no payments.
        call(postJson(INVOICES, invoice(readyOrder, today, true))).andExpect(status().isCreated());
        call(postJson(PAYMENTS, payment("CASH", null, "1000", id, "1000"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ALLOCATION_EXCEEDS_BALANCE"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'sales.invoices' AND entity_id = ?",
                Integer.class, Long.parseLong(id))).isEqualTo(2);
    }

    private String order(String status) {
        String no = "SO-" + status.charAt(0) + "-" + tag;
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.sales_orders (order_no, customer_id, order_date, expected_date, amount_lkr, status)
                VALUES (?, (SELECT id FROM sales.customers WHERE customer_code = ?), ?, ?, 295000, ?) RETURNING id
                """, Long.class, no, customer, today.minusDays(10), today.plusDays(5), status);
        jdbc.update("""
                INSERT INTO sales.sales_order_lines (order_id, species_id, grade, size, quantity_m3, unit_price)
                VALUES (?, (SELECT id FROM admin.species WHERE code = ?), 'A', '2x6', 2.5, 100000)
                """, id, "TK" + tag);
        return no;
    }

    private Map<String, Object> invoice(String orderRef, LocalDate date, boolean issue) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerCode", customer);
        if (orderRef != null) {
            body.put("orderRef", orderRef);
        }
        body.put("issueDate", date.toString());
        body.put("lines", List.of(Map.of("description", "Teak planks 2x6, Grade A", "species", "Teak " + tag, "grade", "A",
                "quantityM3", 2.5, "unitPrice", 100000)));
        body.put("issue", issue);
        return body;
    }

    private Map<String, Object> payment(String method, String reference, String amount, String invoiceId, String allocation) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerCode", customer);
        body.put("date", today.toString());
        body.put("amount", new BigDecimal(amount));
        body.put("method", method);
        if (reference != null) {
            body.put("reference", reference);
        }
        body.put("allocations", List.of(Map.of("invoiceId", invoiceId, "amount", new BigDecimal(allocation))));
        return body;
    }

    private BigDecimal paidTotal(String invoiceId) {
        return jdbc.queryForObject("SELECT paid_total FROM sales.invoices WHERE id = ?", BigDecimal.class, Long.parseLong(invoiceId));
    }

    private static JsonNode find(JsonNode array, String field, String value) {
        for (JsonNode node : array) {
            if (value.equals(node.path(field).asText())) {
                return node;
            }
        }
        throw new AssertionError("No " + field + " = " + value);
    }
}
