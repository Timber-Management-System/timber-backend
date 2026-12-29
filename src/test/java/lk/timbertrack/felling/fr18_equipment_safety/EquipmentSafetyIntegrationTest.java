package lk.timbertrack.felling.fr18_equipment_safety;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EquipmentSafetyIntegrationTest extends ApiTestBase {

    private static final String LABOUR = "/api/v1/felling/labour-records";
    private static final String EQUIPMENT = "/api/v1/felling/equipment-usage";
    private static final String INCIDENTS = "/api/v1/felling/safety-incidents";

    private long openOrder;
    private long completedOrder;
    private long workerId;
    private LocalDate today;

    @BeforeEach
    void data() {
        today = CompanyClock.today();
        openOrder = workOrder("IN_PROGRESS");
        completedOrder = workOrder("COMPLETED");
        workerId = jdbc.queryForObject("INSERT INTO finance.workers (worker_code, full_name) VALUES (?, 'Test worker') RETURNING id",
                Long.class, "W-" + UUID.randomUUID().toString().substring(0, 8));
        signInAs("FIELD_TEAM");
    }

    private long workOrder(String status) {
        return jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, status) VALUES (?, ?) RETURNING id", Long.class,
                "WO-T-" + UUID.randomUUID().toString().substring(0, 8), status);
    }

    private Map<String, Object> labour(long order, LocalDate date, double hours, double overtime) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("workOrderId", order);
        m.put("workerId", workerId);
        m.put("workDate", date.toString());
        m.put("hours", hours);
        m.put("overtimeHours", overtime);
        m.put("task", "Cross-cutting");
        return m;
    }

    private Map<String, Object> equipment(long order, LocalDate date, double hours) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("workOrderId", order);
        m.put("equipment", "Chainsaw");
        m.put("hours", hours);
        m.put("fuelLitres", 6.5);
        m.put("usedOn", date.toString());
        return m;
    }

    private Map<String, Object> incident() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("workOrderId", openOrder);
        m.put("occurredAt", Instant.now().minus(2, ChronoUnit.HOURS).toString());
        m.put("type", "NEAR_MISS");
        m.put("severity", "LOW");
        m.put("description", "A branch fell close to the crew");
        return m;
    }

    private Map<String, Object> action(long version, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("version", version);
        if (reason != null) {
            m.put("reason", reason);
        }
        return m;
    }

    // ---- labour records ----------------------------------------------------------------------------------------

    @Test
    void labourCreateListAndUpdate() throws Exception {
        JsonNode created = body(call(postJson(LABOUR, labour(openOrder, today.minusDays(1), 8, 2))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.workOrderId").value(openOrder)).andExpect(jsonPath("$.hours").value(8)));
        long id = created.get("id").asLong();

        call(getJson(LABOUR + "?workOrderId={wo}", openOrder)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].id").value(id));

        call(putJson(LABOUR + "/{id}", Map.of("hours", 9, "version", created.get("version").asLong()), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.hours").value(9));
        call(putJson(LABOUR + "/{id}", Map.of("hours", 7, "version", created.get("version").asLong()), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void labourChecks() throws Exception {
        Map<String, Object> missing = labour(openOrder, today, 8, 0);
        missing.remove("workDate");
        call(postJson(LABOUR, missing)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        call(postJson(LABOUR, labour(openOrder, today.minusDays(10), 8, 0))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ENTRY_DEADLINE_PASSED"));
        call(postJson(LABOUR, labour(openOrder, today.plusDays(1), 8, 0))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ENTRY_DEADLINE_PASSED"));
        call(postJson(LABOUR, labour(openOrder, today, 20, 6))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT")).andExpect(jsonPath("$.details.field").value("overtimeHours"));
        call(postJson(LABOUR, labour(Long.MAX_VALUE, today, 8, 0))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNKNOWN_WORK_ORDER"));
        call(postJson(LABOUR, labour(completedOrder, today, 8, 0))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_CLOSED"));

        signInAs("AUDITOR");
        call(postJson(LABOUR, labour(openOrder, today, 8, 0))).andExpect(status().isForbidden());
        call(getJson(LABOUR)).andExpect(status().isOk());
    }

    @Test
    void labourIsLockedOnceTheWorkOrderIsCompleted() throws Exception {
        JsonNode created = body(call(postJson(LABOUR, labour(openOrder, today, 8, 0))).andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        long version = created.get("version").asLong();

        call(putJson(LABOUR + "/{id}", Map.of("workDate", today.minusDays(10).toString(), "version", version), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("ENTRY_DEADLINE_PASSED"));
        call(putJson(LABOUR + "/{id}", Map.of("workOrderId", completedOrder, "version", version), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WORK_ORDER_CLOSED"));

        jdbc.update("UPDATE felling.work_orders SET status = 'COMPLETED' WHERE id = ?", openOrder);
        call(putJson(LABOUR + "/{id}", Map.of("hours", 6, "version", version), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WORK_ORDER_CLOSED"));
    }

    // ---- equipment usage ---------------------------------------------------------------------------------------

    @Test
    void equipmentCreateAndChecks() throws Exception {
        JsonNode created = body(call(postJson(EQUIPMENT, equipment(openOrder, today, 6))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipment").value("Chainsaw")));
        long id = created.get("id").asLong();
        call(putJson(EQUIPMENT + "/{id}", Map.of("fuelLitres", 8, "version", created.get("version").asLong()), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fuelLitres").value(8));

        Map<String, Object> missing = equipment(openOrder, today, 6);
        missing.put("equipment", " ");
        call(postJson(EQUIPMENT, missing)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(postJson(EQUIPMENT, equipment(openOrder, today, 25))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT")).andExpect(jsonPath("$.details.field").value("hours"));
        call(postJson(EQUIPMENT, equipment(openOrder, today.minusDays(10), 6))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ENTRY_DEADLINE_PASSED"));
        call(postJson(EQUIPMENT, equipment(completedOrder, today, 6))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_CLOSED"));

        jdbc.update("UPDATE felling.work_orders SET status = 'CANCELLED', cancel_reason = 'Heavy rain on site' WHERE id = ?", openOrder);
        call(putJson(EQUIPMENT + "/{id}", Map.of("hours", 5, "version", created.get("version").asLong() + 1), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WORK_ORDER_CLOSED"));
    }

    // ---- safety incidents --------------------------------------------------------------------------------------

    @Test
    void incidentFullLifecycleWithHistory() throws Exception {
        JsonNode created = body(call(postJson(INCIDENTS, incident())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REPORTED")).andExpect(jsonPath("$.injuredCount").value(0)));
        long id = created.get("id").asLong();
        assertThat(created.get("incidentNo").asText()).startsWith("INC");

        signInAs("FORESTRY_SUPERVISOR");
        JsonNode step = body(call(postJson(INCIDENTS + "/{id}/investigate", action(created.get("version").asLong(), null), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UNDER_INVESTIGATION")));
        call(postJson(INCIDENTS + "/{id}/require-action", action(step.get("version").asLong(), null), id))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        step = body(call(postJson(INCIDENTS + "/{id}/require-action", action(step.get("version").asLong(), "Fit new helmets"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTION_REQUIRED")));

        call(postJson(INCIDENTS + "/{id}/events", Map.of("action", "NOTE", "note", "Helmets ordered"), id)).andExpect(status().isCreated());
        call(postJson(INCIDENTS + "/{id}/events", Map.of("action", "NOTE"), id)).andExpect(status().isBadRequest());

        step = body(call(postJson(INCIDENTS + "/{id}/resolve", action(step.get("version").asLong(), "Helmets fitted"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED")));
        call(putJson(INCIDENTS + "/{id}", Map.of("severity", "HIGH", "version", step.get("version").asLong()), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        call(postJson(INCIDENTS + "/{id}/close", action(step.get("version").asLong(), null), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        call(postJson(INCIDENTS + "/{id}/events", Map.of("note", "Late note"), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        JsonNode events = body(call(getJson(INCIDENTS + "/{id}/events", id)).andExpect(status().isOk()));
        assertThat(events.findValuesAsText("action"))
                .containsExactly("REPORTED", "INVESTIGATE", "REQUIRE_ACTION", "NOTE", "RESOLVE", "CLOSE");
    }

    @Test
    void incidentChecks() throws Exception {
        Map<String, Object> missing = incident();
        missing.remove("severity");
        call(postJson(INCIDENTS, missing)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        Map<String, Object> future = incident();
        future.put("occurredAt", Instant.now().plus(1, ChronoUnit.DAYS).toString());
        call(postJson(INCIDENTS, future)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        Map<String, Object> badOrder = incident();
        badOrder.put("workOrderId", Long.MAX_VALUE);
        call(postJson(INCIDENTS, badOrder)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNKNOWN_WORK_ORDER"));

        // A late report on a completed work order is still accepted.
        Map<String, Object> late = incident();
        late.put("workOrderId", completedOrder);
        late.put("occurredAt", Instant.now().minus(10, ChronoUnit.DAYS).toString());
        JsonNode created = body(call(postJson(INCIDENTS, late)).andExpect(status().isCreated()));
        long id = created.get("id").asLong();

        // Wrong status and a role without APPROVE.
        call(postJson(INCIDENTS + "/{id}/resolve", action(created.get("version").asLong(), "Done"), id)).andExpect(status().isForbidden());
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(INCIDENTS + "/{id}/resolve", action(created.get("version").asLong(), "Done"), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        call(postJson(INCIDENTS + "/{id}/close", action(created.get("version").asLong(), null), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
    }
}
