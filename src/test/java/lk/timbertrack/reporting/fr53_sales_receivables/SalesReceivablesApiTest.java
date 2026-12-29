package lk.timbertrack.reporting.fr53_sales_receivables;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class SalesReceivablesApiTest extends ApiTestBase {

    private static final String URL = "/api/v1/reports/sales-receivables";

    @Test
    void returnsCustomersInvoicesPaymentsAndCreditNotes() throws Exception {
        String key = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LocalDate today = CompanyClock.today();
        String code = "CUS-" + key;

        Long customerId = jdbc.queryForObject("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days)
                VALUES (?, ?, 'COMPANY', 1000000, 30) RETURNING id
                """, Long.class, code, "Customer " + key);
        Long invoiceId = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, issue_date, due_date, subtotal, tax_total, total, status, tax_rate)
                VALUES (?, ?, ?, ?, 100000, 18000, 118000, 'ISSUED', 18) RETURNING id
                """, Long.class, "INV-" + key, customerId, today, today.plusDays(30));
        jdbc.update("""
                INSERT INTO sales.invoice_lines (invoice_id, description, species_name, grade, quantity_m3, unit_price, tax_rate, line_total)
                VALUES (?, 'Teak planks', 'Teak', 'A', 10.000, 10000, 18, 118000)
                """, invoiceId);
        Long paymentId = jdbc.queryForObject("""
                INSERT INTO sales.payments (receipt_no, customer_id, paid_on, amount, method, status, unallocated)
                VALUES (?, ?, ?, 50000, 'CASH', 'CLEARED', 0) RETURNING id
                """, Long.class, "RCP-" + key, customerId, today);
        jdbc.update("""
                INSERT INTO sales.payment_allocations (payment_id, invoice_id, amount, allocated_at)
                VALUES (?, ?, 50000, now())
                """, paymentId, invoiceId);
        Long creditNoteId = jdbc.queryForObject("""
                INSERT INTO sales.credit_notes (credit_note_no, invoice_id, amount, reason, status)
                VALUES (?, ?, 10000, 'Quality claim', 'APPROVED') RETURNING id
                """, Long.class, "CN-" + key, invoiceId);

        signInAs("MANAGEMENT");
        JsonNode body = body(call(getJson(URL)).andExpect(status().isOk()));

        JsonNode customer = find(body.get("customers"), "code", code);
        assertThat(customer.get("name").asText()).isEqualTo("Customer " + key);
        assertThat(customer.get("paymentTermsDays").asInt()).isEqualTo(30);

        JsonNode invoice = find(body.get("invoices"), "number", "INV-" + key);
        assertThat(invoice.get("id").asText()).isEqualTo(String.valueOf(invoiceId));
        assertThat(invoice.get("customerCode").asText()).isEqualTo(code);
        assertThat(invoice.get("status").asText()).isEqualTo("ISSUED");
        assertThat(invoice.get("lines").get(0).get("description").asText()).isEqualTo("Teak planks");
        assertThat(invoice.get("lines").get(0).get("quantityM3").decimalValue()).isEqualByComparingTo("10");

        JsonNode payment = find(body.get("payments"), "receiptNo", "RCP-" + key);
        assertThat(payment.get("customerCode").asText()).isEqualTo(code);
        assertThat(payment.get("amount").decimalValue()).isEqualByComparingTo("50000");
        assertThat(payment.get("allocations").get(0).get("invoiceId").asText()).isEqualTo(String.valueOf(invoiceId));
        assertThat(payment.get("allocations").get(0).get("amount").decimalValue()).isEqualByComparingTo("50000");

        JsonNode note = find(body.get("creditNotes"), "number", "CN-" + key);
        assertThat(note.get("id").asText()).isEqualTo(String.valueOf(creditNoteId));
        assertThat(note.get("invoiceId").asText()).isEqualTo(String.valueOf(invoiceId));
        assertThat(note.get("amount").decimalValue()).isEqualByComparingTo("10000");
    }

    @Test
    void roleWithoutReportsPermissionGets403() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson(URL))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private static JsonNode find(JsonNode rows, String field, String value) {
        for (JsonNode row : rows) {
            if (row.hasNonNull(field) && row.get(field).asText().equals(value)) {
                return row;
            }
        }
        throw new AssertionError("no row with " + field + " = " + value);
    }
}
