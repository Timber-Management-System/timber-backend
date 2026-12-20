package lk.timbertrack.sales.fr42_customer_portal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CustomerPortalIntegrationTest extends ApiTestBase {

    private static final String ACCESS = "/api/v1/sales/portal-access";
    private static final String PORTAL = "/api/v1/portal";

    private String tag;
    private String customer;
    private long customerId;
    private String issued;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        customer = "PT-" + tag;
        customerId = jdbc.queryForObject("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days, contact_name, email, phone)
                VALUES (?, ?, 'Retail', 500000, 30, 'Sunil Fernando', ?, '0712345678') RETURNING id
                """, Long.class, customer, "Southern Homes " + tag, "portal-" + tag.toLowerCase() + "@test.local");
        issued = String.valueOf(invoice("INV-I-" + tag, "ISSUED"));
        invoice("INV-D-" + tag, "DRAFT");
        creditNote("CN-A-" + tag, "APPROVED");
        creditNote("CN-S-" + tag, "SUBMITTED");
    }

    @Test
    void anInvitedCustomerSeesOnlyTheirOwnRecordsAndRaisesCases() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson(ACCESS)).andExpect(status().isForbidden());

        signInAs("SALES");
        JsonNode rows = body(call(getJson(ACCESS)).andExpect(status().isOk()));
        assertThat(find(rows, customer).get("portalAccess").asText()).isEqualTo("NONE");

        String noEmail = "PN-" + tag;
        jdbc.update("INSERT INTO sales.customers (customer_code, name) VALUES (?, 'Walk-in buyer')", noEmail);
        call(postJson(ACCESS + "/{c}/invite", Map.of(), noEmail)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NO_EMAIL"));

        // The contact e-mail of a staff member can't become a customer sign-in.
        long staff = createUser("ACCOUNTANT");
        String clash = "PC-" + tag;
        jdbc.update("INSERT INTO sales.customers (customer_code, name, email) VALUES (?, 'Clash Ltd', "
                + "(SELECT email FROM auth.users WHERE id = ?))", clash, staff);
        call(postJson(ACCESS + "/{c}/invite", Map.of(), clash)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_IN_USE"));

        call(postJson(ACCESS + "/{c}/invite", Map.of(), customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.portalAccess").value("INVITED")).andExpect(jsonPath("$.portalInvitedAt").exists());
        long portalUser = jdbc.queryForObject("SELECT id FROM auth.users WHERE customer_id = ?", Long.class, customerId);
        assertThat(jdbc.queryForObject("""
                SELECT r.code FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id WHERE ur.user_id = ?
                """, String.class, portalUser)).isEqualTo("CUSTOMER");

        // Staff have no customer account.
        call(getJson(PORTAL + "/account")).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_LINKED"));

        signInAsUser(portalUser);
        JsonNode account = body(call(getJson(PORTAL + "/account")).andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.code").value(customer)).andExpect(jsonPath("$.customer.portalAccess").doesNotExist())
                .andExpect(jsonPath("$.invoices.length()").value(1)).andExpect(jsonPath("$.invoices[0].id").value(issued))
                .andExpect(jsonPath("$.creditNotes.length()").value(1)).andExpect(jsonPath("$.creditNotes[0].number").value("CN-A-" + tag)));
        assertThat(account.get("creditNotes").get(0).get("requestedBy").asText()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT portal_access FROM sales.customers WHERE id = ?", String.class, customerId))
                .isEqualTo("ACTIVE");
        // Staff screens are still closed to a customer.
        call(getJson("/api/v1/sales/ledger")).andExpect(status().isForbidden());

        call(postJson(PORTAL + "/cases", Map.of("type", "COMPLAINT", "category", "QUALITY", "description", "Bad"))).andExpect(status()
                .isUnprocessableEntity()).andExpect(jsonPath("$.code").value("TEXT_REQUIRED"));
        call(postJson(PORTAL + "/cases", Map.of("type", "RETURN", "category", "DAMAGED", "description", "Two planks arrived split")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVOICE_REQUIRED"));
        String returnId = body(call(postJson(PORTAL + "/cases", Map.of("type", "RETURN", "invoiceId", issued, "category", "DAMAGED",
                "description", "Two planks arrived split"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INSPECTION")).andExpect(jsonPath("$.channel").value("PORTAL"))
                .andExpect(jsonPath("$.customerCode").value(customer)).andExpect(jsonPath("$.assignedTo").doesNotExist())
                .andExpect(jsonPath("$.messages[0].text").value("Two planks arrived split"))
                .andExpect(jsonPath("$.messages[0].external").value(true))).get("id").asText();

        // Sales answers the customer and adds an internal note; the portal shows only the answer.
        signInAs("SALES");
        call(postJson("/api/v1/sales/cases/{id}/messages", Map.of("text", "We will collect them on Monday.", "external", true), returnId))
                .andExpect(status().isOk());
        call(postJson("/api/v1/sales/cases/{id}/messages", Map.of("text", "Driver to check the strapping.", "external", false), returnId))
                .andExpect(status().isOk());

        signInAsUser(portalUser);
        call(postJson(PORTAL + "/cases/{id}/messages", Map.of("text", "Thank you, Monday is fine."), returnId)).andExpect(status().isOk());
        JsonNode mine = find(body(call(getJson(PORTAL + "/account")).andExpect(status().isOk())).get("cases"), returnId, "id");
        assertThat(mine.get("messages").size()).isEqualTo(3);
        for (JsonNode m : mine.get("messages")) {
            assertThat(m.get("external").asBoolean()).isTrue();
        }

        // Someone else's case doesn't exist for this customer.
        signInAs("SALES");
        String other = "PO-" + tag;
        jdbc.update("INSERT INTO sales.customers (customer_code, name) VALUES (?, 'Other buyer')", other);
        String otherCase = body(call(postJson("/api/v1/sales/cases", Map.of("type", "COMPLAINT", "customerCode", other, "category", "OTHER",
                "channel", "PHONE", "description", "Called about prices"))).andExpect(status().isCreated())).get("id").asText();
        signInAsUser(portalUser);
        call(postJson(PORTAL + "/cases/{id}/messages", Map.of("text", "Hello"), otherCase)).andExpect(status().isNotFound());
    }

    @Test
    void suspendingStopsTheSignInAndReactivatingRestoresIt() throws Exception {
        signInAs("SALES");
        call(postJson(ACCESS + "/{c}/invite", Map.of(), customer)).andExpect(status().isOk());
        long portalUser = jdbc.queryForObject("SELECT id FROM auth.users WHERE customer_id = ?", Long.class, customerId);

        call(postJson(ACCESS + "/{c}/suspend", Map.of("reason", "late"), customer)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(ACCESS + "/{c}/suspend", Map.of("reason", "Account under review by finance"), customer)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM auth.users WHERE id = ?", String.class, portalUser)).isEqualTo("DEACTIVATED");
        assertThat(find(body(call(getJson(ACCESS))), customer).get("portalAccess").asText()).isEqualTo("SUSPENDED");
        call(postJson(ACCESS + "/{c}/suspend", Map.of("reason", "Account under review by finance"), customer))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WRONG_STATUS"));
        call(postJson(ACCESS + "/{c}/invite", Map.of(), customer)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_STATUS"));

        call(postJson(ACCESS + "/{c}/reactivate", Map.of("reason", "Finance review finished"), customer)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM auth.users WHERE id = ?", String.class, portalUser)).isEqualTo("ACTIVE");
        // Never signed in yet, so the invite is still open; a resend keeps it so.
        assertThat(find(body(call(getJson(ACCESS))), customer).get("portalAccess").asText()).isEqualTo("INVITED");
        call(postJson(ACCESS + "/{c}/invite", Map.of(), customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.portalAccess").value("INVITED"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth.users WHERE customer_id = ?", Integer.class, customerId)).isEqualTo(1);
    }

    private long invoice(String no, String status) {
        long id = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, issue_date, due_date, subtotal, tax_total, total, tax_rate, status)
                VALUES (?, ?, ?, ?, 100000, 18000, 118000, 18, ?) RETURNING id
                """, Long.class, no, customerId, CompanyClock.today().minusDays(3), CompanyClock.today().plusDays(27), status);
        jdbc.update("""
                INSERT INTO sales.invoice_lines (invoice_id, description, quantity_m3, unit_price, line_total)
                VALUES (?, 'Mahogany boards', 1, 100000, 100000)
                """, id);
        return id;
    }

    private void creditNote(String no, String status) {
        jdbc.update("INSERT INTO sales.credit_notes (credit_note_no, invoice_id, amount, reason, status) VALUES (?, ?, 5000, 'Short', ?)",
                no, Long.valueOf(issued), status);
    }

    private static JsonNode find(JsonNode rows, String code) {
        return find(rows, code, "code");
    }

    private static JsonNode find(JsonNode rows, String value, String field) {
        for (JsonNode row : rows) {
            if (value.equals(row.get(field).asText())) {
                return row;
            }
        }
        throw new AssertionError("No " + field + " " + value);
    }
}
