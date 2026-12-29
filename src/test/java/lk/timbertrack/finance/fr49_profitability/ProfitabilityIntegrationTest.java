package lk.timbertrack.finance.fr49_profitability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class ProfitabilityIntegrationTest extends ApiTestBase {

    private static final String PROFIT = "/api/v1/finance/profitability";

    @Test
    void revenueLessCreditNotesAgainstCostPerM3WithTheMarginSettings() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        long customer = jdbc.queryForObject("INSERT INTO sales.customers (customer_code, name) VALUES (?, ?) RETURNING id", Long.class,
                "PR-" + tag, "Profit Builders " + tag);
        // 2 m³ x 100 000 + 1 m³ x 50 000 = 250 000 before VAT; 18 % VAT.
        long invoice = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, issue_date, due_date, subtotal, tax_total, total, tax_rate, status)
                VALUES (?, ?, ?, ?, 250000, 45000, 295000, 18, 'ISSUED') RETURNING id
                """, Long.class, "INV-P-" + tag, customer, today.minusDays(2), today.plusDays(28));
        jdbc.update("""
                INSERT INTO sales.invoice_lines (invoice_id, description, species_name, grade, quantity_m3, unit_price, line_total)
                VALUES (?, 'Teak planks', 'Teak', 'A', 2, 100000, 200000), (?, 'Mahogany boards', 'Mahogany', 'B', 1, 50000, 50000)
                """, invoice, invoice);
        // 29 500 credited incl. VAT = 25 000 before VAT, shared 80 / 20 over the lines.
        jdbc.update("INSERT INTO sales.credit_notes (credit_note_no, invoice_id, amount, reason, status) VALUES (?, ?, 29500, 'Damage', 'APPROVED')",
                "CN-P-" + tag, invoice);
        jdbc.update("INSERT INTO sales.credit_notes (credit_note_no, invoice_id, amount, reason, status) VALUES (?, ?, 5000, 'Waiting', 'SUBMITTED')",
                "CN-Q-" + tag, invoice);
        rate("TIMBER", LocalDate.of(2000, 1, 1), 40000);
        rate("SAWMILL", LocalDate.of(2000, 1, 1), 10000);
        rate("TIMBER", today.plusDays(30), 99999);

        signInAs("SALES");
        call(getJson(PROFIT)).andExpect(status().isForbidden());

        signInAs("MANAGEMENT");
        JsonNode data = body(call(getJson(PROFIT)).andExpect(status().isOk()));
        List<JsonNode> mine = new ArrayList<>();
        for (JsonNode line : data.get("lines")) {
            if (String.valueOf(invoice).equals(line.get("invoiceId").asText())) {
                mine.add(line);
            }
        }
        assertThat(mine).hasSize(2);
        JsonNode teak = mine.get(0);
        assertThat(teak.get("product").asText()).isEqualTo("Teak planks");
        assertThat(teak.get("customerName").asText()).isEqualTo("Profit Builders " + tag);
        assertThat(teak.get("revenue").decimalValue()).isEqualByComparingTo("180000");
        assertThat(teak.get("cost").decimalValue()).isEqualByComparingTo("100000");
        assertThat(teak.get("costParts").get("TIMBER").decimalValue()).isEqualByComparingTo("80000");
        assertThat(teak.get("costParts").get("SAWMILL").decimalValue()).isEqualByComparingTo("20000");
        assertThat(teak.get("costParts").get("OVERHEAD").decimalValue()).isEqualByComparingTo("0");
        assertThat(teak.get("site").asText()).isEqualTo("Not traced");
        assertThat(mine.get(1).get("revenue").decimalValue()).isEqualByComparingTo("45000");
        assertThat(mine.get(1).get("cost").decimalValue()).isEqualByComparingTo("50000");
        assertThat(data.get("rates").get(0).get("parts").get("TIMBER").decimalValue()).isEqualByComparingTo("40000");

        // The margin target and floor come from the latest settings in force.
        signInAs("ACCOUNTANT");
        call(postJson(PROFIT + "/margin-settings", Map.of("targetMarginPct", 10, "warningMarginPct", 15, "effectiveFrom", today.toString())))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(postJson(PROFIT + "/margin-settings", Map.of("targetMarginPct", 25, "warningMarginPct", 12, "effectiveFrom", today.toString())))
                .andExpect(status().isCreated());
        call(getJson(PROFIT)).andExpect(status().isOk()).andExpect(jsonPath("$.settings.targetPct").value(25))
                .andExpect(jsonPath("$.settings.floorPct").value(12));
    }

    private void rate(String part, LocalDate from, int value) {
        jdbc.update("""
                INSERT INTO finance.cost_rates (rate_type, value, effective_from, status) VALUES (?, ?, ?, 'APPROVED')
                ON CONFLICT (rate_type, effective_from) DO UPDATE SET value = EXCLUDED.value, status = 'APPROVED'
                """, part, value, from);
    }
}
