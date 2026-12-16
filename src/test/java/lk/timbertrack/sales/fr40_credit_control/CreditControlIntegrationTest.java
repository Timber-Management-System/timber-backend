package lk.timbertrack.sales.fr40_credit_control;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sales.fr40_credit_control.service.CreditControlService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CreditControlIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/sales/credit-control";

    @Autowired
    private CreditControlService credit;

    private String tag;
    private String customer;
    private long bigOrder;
    private long smallOrder;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        customer = "CR-" + tag;
        jdbc.update("""
                INSERT INTO sales.customers (customer_code, name, credit_limit, payment_terms_days, contact_name, email)
                VALUES (?, ?, 300000, 30, 'Kamal Silva', ?)
                """, customer, "Hill Country Builders " + tag, "accounts-" + tag.toLowerCase() + "@test.local");
        // 250 000 + 100 000 on order, nothing invoiced: exposure 350 000 against a 300 000 limit.
        bigOrder = order("SO-B-" + tag, "250000");
        smallOrder = order("SO-S-" + tag, "100000");
    }

    @Test
    void anOverrideNeedsASecondPersonAndOnlyLiftsTheLimit() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson(BASE)).andExpect(status().isForbidden());

        signInAs("ACCOUNTANT");
        call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "SO-S-" + tag, "reason", "urgent")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "NOPE-" + tag, "reason", "Long-standing customer")))
                .andExpect(status().isNotFound());
        String id = body(call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "SO-S-" + tag,
                "reason", "Long-standing customer, pays on time"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING")).andExpect(jsonPath("$.amount").value(100000))
                .andExpect(jsonPath("$.orderRef").value("SO-S-" + tag))).get("id").asText();
        call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "SO-S-" + tag,
                "reason", "Long-standing customer, pays on time"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_REQUESTED"));

        // BR-07: the accountant who asked can't decide it.
        call(postJson(BASE + "/overrides/{id}/decision", Map.of("decision", "APPROVED"), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL"));
        assertThatThrownBy(() -> credit.requireCredit(smallOrder)).isInstanceOf(BusinessRuleViolation.class);

        signInAs("MANAGEMENT");
        call(postJson(BASE + "/overrides/{id}/decision", Map.of("decision", "REJECTED", "note", "no"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(BASE + "/overrides/{id}/decision", Map.of("decision", "APPROVED", "note", "Agreed by phone"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionNote").value("Agreed by phone"));
        call(postJson(BASE + "/overrides/{id}/decision", Map.of("decision", "REJECTED", "note", "Changed my mind about it"), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_PENDING"));

        // The approved order may go out; the other one still takes the customer over the limit.
        credit.requireCredit(smallOrder);
        assertThatThrownBy(() -> credit.requireCredit(bigOrder)).isInstanceOf(BusinessRuleViolation.class);

        // A hold blocks even the order with an approved override.
        signInAs("ACCOUNTANT");
        call(postJson(BASE + "/customers/{c}/hold", Map.of("onHold", true, "reason", "Two invoices over 60 days"), customer))
                .andExpect(status().isOk());
        call(postJson(BASE + "/customers/{c}/hold", Map.of("onHold", true, "reason", "Two invoices over 60 days"), customer))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_NEEDED"));
        assertThatThrownBy(() -> credit.requireCredit(smallOrder)).isInstanceOf(BusinessRuleViolation.class);
        call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "SO-B-" + tag,
                "reason", "Large project order this month"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_ON_HOLD"));
        call(postJson(BASE + "/customers/{c}/hold", Map.of("onHold", false, "reason", "Overdue invoices were paid"), customer))
                .andExpect(status().isOk());
        credit.requireCredit(smallOrder);
    }

    @Test
    void limitChangesHoldsAndRemindersAreLogged() throws Exception {
        signInAs("SALES");
        call(putJson(BASE + "/customers/{c}/limit", Map.of("creditLimit", 500000, "reason", "Annual credit review"), customer))
                .andExpect(status().isForbidden());

        signInAs("ACCOUNTANT");
        call(putJson(BASE + "/customers/{c}/limit", Map.of("creditLimit", -5, "reason", "Annual credit review"), customer))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_LIMIT"));
        call(putJson(BASE + "/customers/{c}/limit", Map.of("creditLimit", 500000, "reason", "short"), customer))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(putJson(BASE + "/customers/{c}/limit", Map.of("creditLimit", 500000, "reason", "Annual credit review"), customer))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT credit_limit FROM sales.customers WHERE customer_code = ?", BigDecimal.class, customer))
                .isEqualByComparingTo("500000");
        credit.requireCredit(bigOrder);

        // Now everything fits, so no override is needed.
        call(postJson(BASE + "/overrides", Map.of("customerCode", customer, "orderRef", "SO-B-" + tag,
                "reason", "Large project order this month"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_NEEDED"));

        signInAs("SALES");
        call(postJson(BASE + "/customers/{c}/reminders", Map.of("note", "Statement attached"), customer)).andExpect(status().isOk());
        String noEmail = "NE-" + tag;
        jdbc.update("INSERT INTO sales.customers (customer_code, name, credit_limit) VALUES (?, 'Cash Buyer', 0)", noEmail);
        call(postJson(BASE + "/customers/{c}/reminders", Map.of(), noEmail)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NO_EMAIL"));

        JsonNode data = body(call(getJson(BASE)).andExpect(status().isOk()));
        JsonNode limit = null;
        JsonNode reminder = null;
        for (JsonNode e : data.get("events")) {
            if (customer.equals(e.get("customerCode").asText()) && "LIMIT".equals(e.get("type").asText())) {
                limit = e;
            }
            if (customer.equals(e.get("customerCode").asText()) && "REMINDER".equals(e.get("type").asText())) {
                reminder = e;
            }
        }
        assertThat(limit).isNotNull();
        assertThat(limit.get("from").decimalValue()).isEqualByComparingTo("300000");
        assertThat(limit.get("to").decimalValue()).isEqualByComparingTo("500000");
        assertThat(limit.get("note").asText()).isEqualTo("Annual credit review");
        assertThat(reminder).isNotNull();
        assertThat(reminder.get("note").asText()).contains("accounts-" + tag.toLowerCase() + "@test.local", "Statement attached");
        assertThat(data.get("ledger").get("customers").size()).isGreaterThanOrEqualTo(2);
    }

    private long order(String no, String amount) {
        return jdbc.queryForObject("""
                INSERT INTO sales.sales_orders (order_no, customer_id, order_date, amount_lkr, status)
                VALUES (?, (SELECT id FROM sales.customers WHERE customer_code = ?), ?, ?, 'CONFIRMED') RETURNING id
                """, Long.class, no, customer, CompanyClock.today(), new BigDecimal(amount));
    }
}
