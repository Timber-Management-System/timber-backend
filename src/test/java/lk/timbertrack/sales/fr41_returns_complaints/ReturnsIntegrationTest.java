package lk.timbertrack.sales.fr41_returns_complaints;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReturnsIntegrationTest extends ApiTestBase {

    private static final String CASES = "/api/v1/sales/cases";
    private static final String LINE = "Teak planks 2x6, Grade A";

    private String tag;
    private String customer;
    private String invoiceId;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        customer = "RC-" + tag;
        jdbc.update("INSERT INTO sales.customers (customer_code, name, credit_limit, payment_terms_days) VALUES (?, ?, 1000000, 30)",
                customer, "Coastal Joinery " + tag);
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false)", "TK" + tag, "Teak " + tag);
        // 2.5 m³ at 100 000 + 18% VAT = 295 000.
        long invoice = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, issue_date, due_date, subtotal, tax_total, total, tax_rate, status)
                VALUES (?, (SELECT id FROM sales.customers WHERE customer_code = ?), ?, ?, 250000, 45000, 295000, 18, 'ISSUED')
                RETURNING id
                """, Long.class, "INV-" + tag, customer, CompanyClock.today().minusDays(5), CompanyClock.today().plusDays(25));
        jdbc.update("""
                INSERT INTO sales.invoice_lines (invoice_id, description, species_id, species_name, grade, quantity_m3, unit_price, line_total)
                VALUES (?, ?, (SELECT id FROM admin.species WHERE code = ?), ?, 'A', 2.5, 100000, 250000)
                """, invoice, LINE, "TK" + tag, "Teak " + tag);
        invoiceId = String.valueOf(invoice);
    }

    @Test
    void aReturnIsInspectedCreditedByASecondPersonAndRegradedIntoStock() throws Exception {
        signInAs("FIELD_TEAM");
        call(postJson(CASES, returnOf(1.5))).andExpect(status().isForbidden());

        signInAs("SALES");
        Map<String, Object> noInvoice = returnOf(1.5);
        noInvoice.remove("invoiceId");
        call(postJson(CASES, noInvoice)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVOICE_REQUIRED"));
        call(postJson(CASES, returnOf(3))).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("BAD_QUANTITY"));
        Map<String, Object> empty = returnOf(1);
        empty.put("items", List.of());
        call(postJson(CASES, empty)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("NO_ITEMS"));

        JsonNode created = body(call(postJson(CASES, returnOf(1.5))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INSPECTION")).andExpect(jsonPath("$.type").value("RETURN"))
                .andExpect(jsonPath("$.customerCode").value(customer)).andExpect(jsonPath("$.invoiceId").value(invoiceId))
                .andExpect(jsonPath("$.items[0].unitPrice").value(100000)).andExpect(jsonPath("$.dueBy")
                        .value(CompanyClock.today().plusDays(7).toString())));
        String id = created.get("id").asText();
        assertThat(created.get("ref").asText()).startsWith("RC-");

        // The yard inspects; sales can't.
        call(postJson(CASES + "/{id}/inspection", Map.of("acceptedM3", 1, "condition", "REGRADE", "notes", "Edges split"), id))
                .andExpect(status().isForbidden());
        signInAs("YARD_MANAGER");
        call(postJson(CASES + "/{id}/inspection", Map.of("acceptedM3", 2, "condition", "REGRADE", "notes", "Edges split"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("ACCEPTED_TOO_HIGH"));
        call(postJson(CASES + "/{id}/inspection", Map.of("acceptedM3", 1, "condition", "REGRADE", "notes", "Edges split"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.inspection.acceptedM3").value(1)).andExpect(jsonPath("$.inspection.condition").value("REGRADE"))
                .andExpect(jsonPath("$.inspection.stockMovementId").doesNotExist());

        long proposer = signInAs("SALES");
        call(postJson(CASES + "/{id}/resolution", Map.of("type", "CREDIT_NOTE", "amount", 0, "note", "Credit the split planks"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("AMOUNT_REQUIRED"));
        call(postJson(CASES + "/{id}/resolution", Map.of("type", "CREDIT_NOTE", "amount", 300000, "note", "Credit the split planks"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("AMOUNT_TOO_HIGH"));
        JsonNode proposed = body(call(postJson(CASES + "/{id}/resolution",
                Map.of("type", "CREDIT_NOTE", "amount", 118000, "note", "Credit the split planks"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWAITING_APPROVAL")).andExpect(jsonPath("$.resolution.status").value("PENDING"))
                .andExpect(jsonPath("$.resolution.amount").value(118000)));
        String creditNote = proposed.get("resolution").get("creditNoteId").asText();
        assertThat(jdbc.queryForObject("SELECT status FROM sales.credit_notes WHERE id = ?", String.class, Long.valueOf(creditNote)))
                .isEqualTo("SUBMITTED");

        // Yard approvers decide write-offs, not credit notes.
        signInAs("YARD_MANAGER");
        call(postJson(CASES + "/{id}/resolution/decision", Map.of("decision", "APPROVED"), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_AN_APPROVER"));

        // BR-07: a manager who proposed it can't approve it.
        long manager = signInAs("MANAGEMENT");
        jdbc.update("UPDATE sales.case_resolutions SET created_by = ? WHERE case_id = ?", manager, Long.valueOf(id));
        call(postJson(CASES + "/{id}/resolution/decision", Map.of("decision", "APPROVED"), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL"));
        jdbc.update("UPDATE sales.case_resolutions SET created_by = ? WHERE case_id = ?", proposer, Long.valueOf(id));

        signInAs("MANAGEMENT");
        JsonNode resolved = body(call(postJson(CASES + "/{id}/resolution/decision", Map.of("decision", "APPROVED", "note", "OK to credit"),
                id)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolution.status").value("APPROVED")).andExpect(jsonPath("$.messages[0].external").value(false)));
        assertThat(jdbc.queryForObject("SELECT status FROM sales.credit_notes WHERE id = ?", String.class, Long.valueOf(creditNote)))
                .isEqualTo("APPROVED");

        // The re-grade went back into stock as grade C once approved.
        long movement = Long.parseLong(resolved.get("inspection").get("stockMovementId").asText());
        Map<String, Object> received = jdbc.queryForMap("""
                SELECT m.type, m.quantity_m3, m.reference_type, s.grade, s.on_hand_m3, l.code
                  FROM inventory.stock_movements m
                  JOIN inventory.stock_items s ON s.id = m.item_id
                  JOIN inventory.locations l ON l.id = m.to_location_id
                 WHERE m.id = ?
                """, movement);
        assertThat(received.get("type")).isEqualTo("RECEIVE");
        assertThat(received.get("reference_type")).isEqualTo("SALES_CASE");
        assertThat(received.get("grade")).isEqualTo("C");
        assertThat(received.get("code")).isEqualTo("RETURNS");
        assertThat((BigDecimal) received.get("on_hand_m3")).isEqualByComparingTo("1");

        // The ledger shows the case and the approved credit note against the invoice.
        signInAs("ACCOUNTANT");
        JsonNode ledger = body(call(getJson("/api/v1/sales/ledger")).andExpect(status().isOk()));
        assertThat(find(ledger.get("cases"), "id", id).get("status").asText()).isEqualTo("RESOLVED");
        JsonNode note = find(ledger.get("creditNotes"), "id", creditNote);
        assertThat(note.get("status").asText()).isEqualTo("APPROVED");
        assertThat(note.get("caseId").asText()).isEqualTo(id);
        assertThat(note.get("decisionNote").asText()).isEqualTo("OK to credit");

        signInAs("SALES");
        call(postJson(CASES + "/{id}/close", Map.of(), id)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        call(postJson(CASES + "/{id}/close", Map.of(), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_STATUS"));
    }

    @Test
    void complaintsAreAnsweredRejectedOrResolvedAndRestockGoesBackAtOnce() throws Exception {
        signInAs("SALES");
        Map<String, Object> complaint = new LinkedHashMap<>();
        complaint.put("type", "COMPLAINT");
        complaint.put("customerCode", customer);
        complaint.put("category", "LATE_DELIVERY");
        complaint.put("channel", "PHONE");
        complaint.put("description", "bad");
        complaint.put("items", List.of());
        complaint.put("needsInspection", false);
        call(postJson(CASES, complaint)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("TEXT_REQUIRED"));
        complaint.put("description", "Lorry came two days late");
        String late = body(call(postJson(CASES, complaint)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))).get("id").asText();

        call(postJson(CASES + "/{id}/messages", Map.of("text", " ", "external", true), late)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TEXT_REQUIRED"));
        call(postJson(CASES + "/{id}/messages", Map.of("text", "Sorry, the lorry broke down.", "external", true), late))
                .andExpect(status().isOk());
        call(postJson(CASES + "/{id}/messages", Map.of("text", "Check the transport schedule.", "external", false), late))
                .andExpect(status().isOk()).andExpect(jsonPath("$.messages.length()").value(2))
                .andExpect(jsonPath("$.messages[0].external").value(true)).andExpect(jsonPath("$.messages[1].external").value(false));
        // Nothing to approve: an apology resolves it now.
        call(postJson(CASES + "/{id}/resolution", Map.of("type", "NO_ACTION", "note", "Apologised and noted"), late))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolution.status").value("APPROVED")).andExpect(jsonPath("$.resolution.decidedBy").exists());

        // A claim that isn't valid is rejected with a reason the customer sees, never deleted.
        complaint.put("category", "QUALITY");
        complaint.put("description", "Planks have knots");
        String invalid = body(call(postJson(CASES, complaint)).andExpect(status().isCreated())).get("id").asText();
        call(postJson(CASES + "/{id}/reject", Map.of("reason", "no"), invalid)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(CASES + "/{id}/reject", Map.of("reason", "Knots are within Grade A tolerance"), invalid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.messages[0].external").value(true));

        // A replacement waits for approval; rejecting it sends the case back to OPEN.
        complaint.put("description", "Wrong size delivered");
        complaint.put("category", "WRONG_SIZE");
        complaint.put("invoiceId", invoiceId);
        String replace = body(call(postJson(CASES, complaint)).andExpect(status().isCreated())).get("id").asText();
        call(postJson(CASES + "/{id}/resolution", Map.of("type", "REPLACEMENT", "note", "Send the right size"), replace))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AWAITING_APPROVAL"));
        signInAs("OWNER");
        call(postJson(CASES + "/{id}/resolution/decision", Map.of("decision", "REJECTED", "note", "Short"), replace))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(CASES + "/{id}/resolution/decision", Map.of("decision", "REJECTED", "note", "Offer a credit note instead"), replace))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.resolution.status").value("REJECTED"));

        // A restocked return goes back into stock with the invoice grade as soon as it is inspected.
        signInAs("SALES");
        String restock = body(call(postJson(CASES, returnOf(0.5))).andExpect(status().isCreated())).get("id").asText();
        signInAs("YARD_MANAGER");
        JsonNode inspected = body(call(postJson(CASES + "/{id}/inspection", Map.of("acceptedM3", 0.5, "condition", "RESTOCK"), restock))
                .andExpect(status().isOk()));
        long movement = Long.parseLong(inspected.get("inspection").get("stockMovementId").asText());
        assertThat(jdbc.queryForObject("SELECT s.grade FROM inventory.stock_movements m JOIN inventory.stock_items s ON s.id = m.item_id "
                + "WHERE m.id = ?", String.class, movement)).isEqualTo("A");
        call(postJson(CASES + "/{id}/inspection", Map.of("acceptedM3", 0.5, "condition", "RESTOCK"), restock))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WRONG_STATUS"));
    }

    private Map<String, Object> returnOf(double quantity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "RETURN");
        body.put("customerCode", customer);
        body.put("invoiceId", invoiceId);
        body.put("category", "DAMAGED");
        body.put("channel", "VISIT");
        body.put("description", "Planks split on arrival");
        body.put("items", List.of(Map.of("description", LINE, "quantityM3", quantity, "unitPrice", 1)));
        body.put("needsInspection", true);
        return body;
    }

    private static JsonNode find(JsonNode list, String field, String value) {
        for (JsonNode node : list) {
            if (value.equals(node.get(field).asText())) {
                return node;
            }
        }
        throw new AssertionError("No " + field + " " + value);
    }
}
