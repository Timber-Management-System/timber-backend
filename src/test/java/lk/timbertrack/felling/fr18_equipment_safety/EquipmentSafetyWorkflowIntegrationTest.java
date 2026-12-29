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

/** The FR-18 page flow: equipment and labour approval workflow (BR-07, BR-09), and incident details with history. */
class EquipmentSafetyWorkflowIntegrationTest extends ApiTestBase {

    private static final String EQUIPMENT = "/api/v1/felling/equipment-usage";
    private static final String LABOUR = "/api/v1/felling/labour-records";
    private static final String INCIDENTS = "/api/v1/felling/safety-incidents";

    private long order;
    private String orderNo;
    private String workerCode;
    private LocalDate today;

    @BeforeEach
    void data() {
        today = CompanyClock.today();
        String tag = UUID.randomUUID().toString().substring(0, 8);
        long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class,
                "S-" + tag, "Kanneliya " + tag);
        long lot = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'L3') RETURNING id", Long.class, site);
        orderNo = "WO-W-" + tag;
        order = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, status, lot_id) VALUES (?, 'IN_PROGRESS', ?) RETURNING id",
                Long.class, orderNo, lot);
        workerCode = "EMP-" + tag;
        jdbc.update("INSERT INTO finance.workers (worker_code, full_name) VALUES (?, 'Sunil Bandara')", workerCode);
    }

    private Map<String, Object> equipment() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("workOrderId", order);
        m.put("usedOn", today.toString());
        m.put("equipmentType", "CHAINSAW");
        m.put("equipmentCode", "CS-014");
        m.put("operatorName", "Sunil Bandara");
        m.put("startTime", "07:00");
        m.put("endTime", "15:20");
        m.put("fuelLitres", 9.5);
        m.put("condition", "NEEDS_SERVICE");
        m.put("notes", "Chain worn");
        return m;
    }

    private static Map<String, Object> action(JsonNode record, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("version", record.get("version").asLong());
        if (reason != null) {
            m.put("reason", reason);
        }
        return m;
    }

    @Test
    void equipmentGoesThroughTheApprovalWorkflow() throws Exception {
        long recorder = signInAs("FIELD_TEAM");
        JsonNode draft = body(call(postJson(EQUIPMENT, equipment())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.hours").value(8.25))                 // 07:00-15:20, to the quarter hour
                .andExpect(jsonPath("$.startTime").value("07:00:00"))
                .andExpect(jsonPath("$.equipment").value("CS-014"))
                .andExpect(jsonPath("$.names.workOrderNo").value(orderNo))
                .andExpect(jsonPath("$.names.siteName").value(org.hamcrest.Matchers.endsWith(" / L3")))
                .andExpect(jsonPath("$.names.recordedBy").value("Test FIELD_TEAM")));
        long id = draft.get("id").asLong();

        Map<String, Object> backwards = equipment();
        backwards.put("endTime", "06:00");
        call(postJson(EQUIPMENT, backwards)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.details.field").value("endTime"));

        JsonNode submitted = body(call(postJson(EQUIPMENT + "/{id}/submit", action(draft, null), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED")).andExpect(jsonPath("$.submittedAt").isNotEmpty()));
        // FIELD_TEAM has no APPROVE right.
        call(postJson(EQUIPMENT + "/{id}/approve", action(submitted, null), id)).andExpect(status().isForbidden());

        // BR-07: a supervisor who changed the details may not approve them.
        long editor = signInAs("FORESTRY_SUPERVISOR");
        JsonNode edited = body(call(putJson(EQUIPMENT + "/{id}", Map.of("fuelLitres", 10, "version", submitted.get("version").asLong()), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.editedBy").value(editor)).andExpect(jsonPath("$.status").value("SUBMITTED")));
        call(postJson(EQUIPMENT + "/{id}/approve", action(edited, null), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // Returned for correction, fixed by the recorder, sent again, approved by another supervisor.
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(EQUIPMENT + "/{id}/return", action(edited, null), id)).andExpect(status().isBadRequest());
        JsonNode returned = body(call(postJson(EQUIPMENT + "/{id}/return", action(edited, "Fuel looks too high"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.returnNote").value("Fuel looks too high")));
        signInAsUser(recorder);
        JsonNode again = body(call(putJson(EQUIPMENT + "/{id}", Map.of("fuelLitres", 9, "submit", true, "version",
                returned.get("version").asLong()), id)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED")));
        assertThat(again.has("returnNote")).isFalse();
        signInAs("FORESTRY_SUPERVISOR");
        JsonNode approved = body(call(postJson(EQUIPMENT + "/{id}/approve", action(again, null), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.names.approvedBy").value("Test FORESTRY_SUPERVISOR")));

        // Approved records are locked (BR-09: never deleted, never changed).
        call(putJson(EQUIPMENT + "/{id}", Map.of("fuelLitres", 1, "version", approved.get("version").asLong()), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        call(postJson(EQUIPMENT + "/{id}/void", action(approved, "Mistake"), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        call(getJson(EQUIPMENT + "?status=APPROVED&workOrderId={wo}", order)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id));
    }

    @Test
    void equipmentCanBeVoidedWithAReason() throws Exception {
        long recorder = signInAs("FIELD_TEAM");
        Map<String, Object> body = equipment();
        body.put("submit", true);
        JsonNode submitted = body(call(postJson(EQUIPMENT, body)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED")));
        long id = submitted.get("id").asLong();
        call(postJson(EQUIPMENT + "/{id}/void", action(submitted, " "), id)).andExpect(status().isBadRequest());
        call(postJson(EQUIPMENT + "/{id}/void", action(submitted, "Duplicate of a paper entry"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOID")).andExpect(jsonPath("$.voidedBy").value(recorder))
                .andExpect(jsonPath("$.names.voidedBy").value("Test FIELD_TEAM"));
    }

    @Test
    void labourKnowsWorkersCasualWorkersAndAttendance() throws Exception {
        signInAs("FIELD_TEAM");
        Map<String, Object> worked = new LinkedHashMap<>();
        worked.put("workOrderId", order);
        worked.put("workDate", today.toString());
        worked.put("workerCode", workerCode.toLowerCase());
        worked.put("role", "FELLER");
        worked.put("attendance", "PRESENT");
        worked.put("startTime", "06:30");
        worked.put("endTime", "14:30");
        worked.put("overtimeHours", 1);
        worked.put("task", "Felling");
        JsonNode record = body(call(postJson(LABOUR, worked)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.workerCode").value(workerCode)).andExpect(jsonPath("$.workerName").value("Sunil Bandara"))
                .andExpect(jsonPath("$.hours").value(8)).andExpect(jsonPath("$.status").value("DRAFT")));

        Map<String, Object> casual = new LinkedHashMap<>(worked);
        casual.remove("workerCode");
        casual.put("workerName", "Kamal (casual)");
        casual.put("attendance", "ABSENT");
        call(postJson(LABOUR, casual)).andExpect(status().isCreated()).andExpect(jsonPath("$.workerName").value("Kamal (casual)"))
                .andExpect(jsonPath("$.hours").value(0)).andExpect(jsonPath("$.overtimeHours").value(0))
                .andExpect(jsonPath("$.workerId").doesNotExist());

        Map<String, Object> nobody = new LinkedHashMap<>(worked);
        nobody.remove("workerCode");
        call(postJson(LABOUR, nobody)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.details.field").value("workerName"));
        Map<String, Object> unknown = new LinkedHashMap<>(worked);
        unknown.put("workerCode", "NOBODY-1");
        call(postJson(LABOUR, unknown)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_WORKER"));

        long id = record.get("id").asLong();
        JsonNode submitted = body(call(postJson(LABOUR + "/{id}/submit", action(record, null), id)).andExpect(status().isOk()));
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(LABOUR + "/{id}/approve", action(submitted, null), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.approvedAt").isNotEmpty());
    }

    @Test
    void incidentsCarryTheirDetailsAndHistory() throws Exception {
        long reporter = signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("workOrderId", order);
        report.put("occurredAt", Instant.now().minus(3, ChronoUnit.HOURS).toString());
        report.put("type", "INJURY");
        report.put("severity", "HIGH");
        report.put("description", "Cut on the left hand");
        report.put("injuredCount", 1);
        report.put("location", "Landing 2");
        report.put("peopleInvolved", "Ruwan Kumara");
        report.put("equipmentInvolved", "CS-009");
        report.put("immediateAction", "First aid, sent to the clinic");
        JsonNode created = body(call(postJson(INCIDENTS, report)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.location").value("Landing 2")).andExpect(jsonPath("$.immediateAction").value("First aid, sent to the clinic"))
                .andExpect(jsonPath("$.names.workOrderNo").value(orderNo)).andExpect(jsonPath("$.names.recordedBy").value("Test FORESTRY_SUPERVISOR"))
                .andExpect(jsonPath("$.history.length()").value(1)).andExpect(jsonPath("$.history[0].action").value("REPORTED")));
        long id = created.get("id").asLong();

        signInAs("FORESTRY_SUPERVISOR");
        JsonNode step = body(call(postJson(INCIDENTS + "/{id}/investigate", action(created, null), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(2)));
        step = body(call(postJson(INCIDENTS + "/{id}/require-action", action(step, "New gloves for the crew"), id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.correctiveAction").value("New gloves for the crew")));
        step = body(call(postJson(INCIDENTS + "/{id}/resolve", action(step, "Gloves issued"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("Gloves issued")).andExpect(jsonPath("$.history[3].by").value("Test FORESTRY_SUPERVISOR")));

        // BR-07: the person who reported it does not close it.
        signInAsUser(reporter);
        call(postJson(INCIDENTS + "/{id}/close", action(step, null), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(INCIDENTS + "/{id}/close", action(step, null), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED")).andExpect(jsonPath("$.history.length()").value(5));
    }
}
