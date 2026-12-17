package lk.timbertrack.finance.fr47_wages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WagesIntegrationTest extends ApiTestBase {

    private static final String WAGES = "/api/v1/finance/wages";

    private String worker;
    private LocalDate monday;

    @BeforeEach
    void data() throws Exception {
        worker = "W-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        monday = CompanyClock.today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        signInAs("ACCOUNTANT");
        call(postJson("/api/v1/finance/workers", Map.of("workerCode", worker, "fullName", "Sunil Perera", "crew", "FELLING",
                "site", "Block A", "dailyRate", 3000, "overtimeRate", 500))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.crew").value("FELLING"));
    }

    @Test
    void aWeekIsEnteredOnTimeApprovedBySomeoneElseAndCorrectedWithAReason() throws Exception {
        signInAs("ACCOUNTANT");
        call(postJson(WAGES, wage(monday.plusWeeks(1), 5))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("FUTURE_DATE"));
        call(postJson(WAGES, wage(monday.minusWeeks(3), 5))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ENTRY_TOO_LATE"));
        call(postJson(WAGES, wage(monday, 8))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_NUMBERS")).andExpect(jsonPath("$.details.problem").value("TOO_MANY_DAYS"));
        Map<String, Object> tooMuch = wage(monday, 1);
        tooMuch.put("deductions", 99999);
        call(postJson(WAGES, tooMuch)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details.problem").value("DEDUCTIONS_TOO_HIGH"));

        // Last week is always within the 7 days; any day of the week is stored as its Monday.
        String id = body(call(postJson(WAGES, wage(monday.minusDays(5), 5))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED")).andExpect(jsonPath("$.workerId").value(worker))
                .andExpect(jsonPath("$.weekStart").value(monday.minusWeeks(1).toString()))
                .andExpect(jsonPath("$.enteredBy").exists())).get("id").asText();
        Map<String, Object> totals = jdbc.queryForMap("SELECT gross, net FROM finance.wage_records WHERE id = ?", Long.valueOf(id));
        // 5 x 3000 + 4 x 500 + 1500 = 18 500; less 800 = 17 700.
        assertThat((BigDecimal) totals.get("gross")).isEqualByComparingTo("18500");
        assertThat((BigDecimal) totals.get("net")).isEqualByComparingTo("17700");
        call(postJson(WAGES, wage(monday.minusWeeks(1), 5))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));

        // BR-07: not by the person who entered it.
        call(postJson(WAGES + "/approve", Map.of("ids", List.of(id)))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL"));
        signInAs("OWNER");
        call(postJson(WAGES + "/approve", Map.of("ids", List.of(id, "nope")))).andExpect(status().isOk()).andExpect(jsonPath("$").value(1));

        // BR-09: a correction keeps the old and new values and needs approval again.
        signInAs("ACCOUNTANT");
        Map<String, Object> fix = new LinkedHashMap<>(wage(monday, 5));
        fix.remove("workerId");
        fix.remove("weekStart");
        fix.put("otHours", 6);
        fix.put("reason", "short");
        call(postJson(WAGES + "/{id}/adjustments", fix, id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        fix.put("reason", "Saturday overtime was missed on the timesheet");
        call(postJson(WAGES + "/{id}/adjustments", fix, id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED")).andExpect(jsonPath("$.approvedBy").doesNotExist())
                .andExpect(jsonPath("$.otHours").value(6)).andExpect(jsonPath("$.adjustments[0].changes[0].field").value("otHours"))
                .andExpect(jsonPath("$.adjustments[0].changes[0].from").value(4))
                .andExpect(jsonPath("$.adjustments[0].changes[0].to").value(6));
        assertThat(jdbc.queryForObject("SELECT gross FROM finance.wage_records WHERE id = ?", BigDecimal.class, Long.valueOf(id)))
                .isEqualByComparingTo("19500");

        signInAs("OWNER");
        call(postJson(WAGES + "/approve", Map.of("ids", List.of(id)))).andExpect(status().isOk()).andExpect(jsonPath("$").value(1));

        // Wages are personal data: finance and the Auditor see them, Sales does not.
        signInAs("SALES");
        call(getJson(WAGES)).andExpect(status().isForbidden());
        call(getJson("/api/v1/finance/workers")).andExpect(status().isForbidden());
        signInAs("AUDITOR");
        JsonNode data = body(call(getJson(WAGES)).andExpect(status().isOk()));
        JsonNode record = null;
        for (JsonNode r : data.get("records")) {
            if (id.equals(r.get("id").asText())) {
                record = r;
            }
        }
        assertThat(record).isNotNull();
        assertThat(record.get("status").asText()).isEqualTo("APPROVED");
        assertThat(record.get("approvedBy").asText()).isNotBlank();
        assertThat(data.get("workers").findValuesAsText("id")).contains(worker);
        assertThat(data.get("output").isObject()).isTrue();
    }

    private Map<String, Object> wage(LocalDate week, int days) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("workerId", worker);
        body.put("weekStart", week.toString());
        body.put("daysWorked", days);
        body.put("dailyRate", 3000);
        body.put("otHours", 4);
        body.put("otRate", 500);
        body.put("allowances", 1500);
        body.put("deductions", 800);
        return body;
    }
}
