package lk.timbertrack.sawmill.fr25_processing_orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType;
import java.math.BigDecimal;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class ProcessingOrderApiTest {
    private static final String BASE = "/api/v1/sawmill/processing-orders";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired AppUserDetailsService userDetails;
    @Autowired ObjectMapper mapper;

    @Test
    void createListGetUpdateCancelAndRejectStaleVersion() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        JsonNode created = createDraft(admin, "{}");
        long id = created.get("id").asLong();
        long version = created.get("version").asLong();
        mvc.perform(get(BASE).param("q", created.get("orderNo").asText()).with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(BASE + "/" + id).with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        long millId = mill();
        JsonNode updated = json(putJson(BASE + "/" + id, admin, """
                {"version":%d,"plannedDate":"2026-12-20","locationId":%d,"operatorId":%d,"draftStep":2}
                """.formatted(version, millId, admin.id()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.draftStep").value(2))
                .andExpect(jsonPath("$.locationId").value((int) millId)).andReturn());
        long current = updated.get("version").asLong();
        putJson(BASE + "/" + id, admin, "{\"version\":" + version + ",\"draftStep\":1}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        postJson(BASE + "/" + id + "/cancel", admin, action(current))
                .andExpect(status().isBadRequest());
        JsonNode cancelled = json(postJson(BASE + "/" + id + "/cancel", admin,
                "{\"version\":" + current + ",\"reason\":\"Plan changed\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Plan changed")).andReturn());
        putJson(BASE + "/" + id, admin, "{\"version\":" + cancelled.get("version").asLong() + ",\"draftStep\":0}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        assertEquals("Plan changed", jdbc.queryForObject(
                "SELECT cancel_reason FROM sawmill.processing_orders WHERE id = ?", String.class, id));
    }

    @Test
    void draftsCanShareLogButCannotDuplicateWithinSameOrderAndVoidsRetainHistory() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        LogFixture f = log("RECEIVED", "AVAILABLE");
        long first = createDraft(admin, "{}").get("id").asLong();
        long second = createDraft(admin, "{}").get("id").asLong();
        mvc.perform(get(BASE + "/available-logs/" + f.logId()).with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.volumeM3").value(0.251));
        JsonNode line = addInput(admin, first, f);
        addInput(admin, second, f);
        postJson(BASE + "/" + first + "/inputs", admin, inputBody(f))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DATA_CONFLICT"));
        mvc.perform(get(BASE + "/" + first + "/inputs").with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        long lineId = line.get("id").asLong();
        long version = line.get("version").asLong();
        String path = BASE + "/" + first + "/inputs/" + lineId + "/void";
        postJson(path, admin, action(version + 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        postJson(path, admin, action(version)).andExpect(status().isOk())
                .andExpect(jsonPath("$.voided").value(true));
        mvc.perform(get(BASE + "/" + first + "/inputs").with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        addInput(admin, first, f);
        assertEquals(Boolean.TRUE, jdbc.queryForObject("SELECT voided FROM sawmill.processing_inputs WHERE id = ?", Boolean.class, lineId));
        assertEquals(new BigDecimal("0.000"), jdbc.queryForObject(
                "SELECT reserved_m3 FROM inventory.stock_items WHERE id = ?", BigDecimal.class, f.stockId()));
    }

    @Test
    void rejectsUnreceivedReservedAllocatedAndClientSuppliedVolume() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        long order = createDraft(admin, "{}").get("id").asLong();
        LogFixture unreceived = log("IN_TRANSIT", "AVAILABLE");
        postJson(BASE + "/" + order + "/inputs", admin, inputBody(unreceived))
                .andExpect(status().isConflict());
        LogFixture reserved = log("RECEIVED", "AVAILABLE");
        jdbc.update("UPDATE inventory.stock_items SET reserved_m3 = 0.100 WHERE id = ?", reserved.stockId());
        postJson(BASE + "/" + order + "/inputs", admin, inputBody(reserved))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("STOCK_INSUFFICIENT"));
        LogFixture available = log("RECEIVED", "AVAILABLE");
        postJson(BASE + "/" + order + "/inputs", admin, "{\"logId\":" + available.logId() + ",\"volumeM3\":0.001}")
                .andExpect(status().isBadRequest());
        long owner = createDraft(admin, "{}").get("id").asLong();
        addInput(admin, owner, available);
        // Simulate a pre-existing allocation by an integrated workflow; without releasing it.
        jdbc.update("UPDATE sawmill.processing_inputs SET allocated = true WHERE order_id = ?", owner);
        postJson(BASE + "/" + order + "/inputs", admin, inputBody(available))
                .andExpect(status().isConflict());
    }

    @Test
    void validatesPlannedOutputAndPreventsRemovingRequiredInput() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        long order = createDraft(admin, "{}").get("id").asLong();
        LogFixture fixture = log("RECEIVED", "AVAILABLE");
        JsonNode line = addInput(admin, order, fixture);
        String path = BASE + "/" + order + "/planned-outputs";
        JsonNode output = json(postJson(path, admin, plannedBody(20, null))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.volumeM3").value(0.180))
                .andReturn());
        mvc.perform(get(path).with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        postJson(path, admin, plannedBody(20, null)).andExpect(status().isBadRequest());
        postJson(BASE + "/" + order + "/inputs/" + line.get("id").asLong() + "/void", admin,
                action(line.get("version").asLong())).andExpect(status().isBadRequest());
        long outputId = output.get("id").asLong();
        long version = output.get("version").asLong();
        putJson(path + "/" + outputId, admin, plannedBody(10, version + 1))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        JsonNode edited = json(putJson(path + "/" + outputId, admin, plannedBody(10, version))
                .andExpect(status().isOk()).andExpect(jsonPath("$.volumeM3").value(0.090)).andReturn());
        postJson(path + "/" + outputId + "/void", admin, action(edited.get("version").asLong()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.voided").value(true));
        mvc.perform(get(path).with(user(admin.principal())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        postJson(BASE + "/" + order + "/inputs/" + line.get("id").asLong() + "/void", admin,
                action(line.get("version").asLong())).andExpect(status().isOk());
    }

    @Test
    void releaseReservesStartIssuesAndCompleteNeedsPostedOutput() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        JsonNode draft = createDraft(admin, """
                {"plannedDate":"2026-12-20","locationId":%d,"operatorId":%d,"draftStep":2}
                """.formatted(mill(), admin.id()));
        long id = draft.get("id").asLong();
        long version = draft.get("version").asLong();
        String path = BASE + "/" + id;
        postJson(path + "/release", admin, action(version)).andExpect(status().isBadRequest());
        postJson(path + "/start", admin, action(version)).andExpect(status().isConflict());
        LogFixture fixture = log("RECEIVED", "AVAILABLE");
        addInput(admin, id, fixture);
        JsonNode released = json(postJson(path + "/release", admin, action(version)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NOT_STARTED")).andReturn());
        assertStock(fixture, "0.251", "0.251");
        JsonNode started = json(postJson(path + "/start", admin, action(released.get("version").asLong()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS")).andReturn());
        assertStock(fixture, "0.000", "0.000");
        // The log has gone to the saw, so it is no longer counted as a piece in the yard.
        assertEquals(0, jdbc.queryForObject("SELECT on_hand_qty FROM inventory.stock_items WHERE id = ?",
                Integer.class, fixture.stockId()));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM inventory.stock_movements WHERE type = 'ISSUE' AND reference_id = ?",
                Integer.class, id));
        postJson(path + "/complete", admin, action(started.get("version").asLong())).andExpect(status().isConflict());
        jdbc.update("INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, status) VALUES (?, ?, ?, 'POSTED')",
                "OUT-" + id, id, "B-" + id);
        postJson(path + "/complete", admin, action(started.get("version").asLong()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        assertEquals("PROCESSED", jdbc.queryForObject("SELECT status FROM felling.logs WHERE id = ?", String.class, fixture.logId()));
    }

    @Test
    void cancellingAReleasedOrderFreesTheStock() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        JsonNode draft = createDraft(admin, """
                {"plannedDate":"2026-12-20","locationId":%d,"operatorId":%d,"draftStep":2}
                """.formatted(mill(), admin.id()));
        long id = draft.get("id").asLong();
        LogFixture fixture = log("RECEIVED", "AVAILABLE");
        addInput(admin, id, fixture);
        JsonNode released = json(postJson(BASE + "/" + id + "/release", admin, action(draft.get("version").asLong()))
                .andExpect(status().isOk()).andReturn());
        postJson(BASE + "/" + id + "/cancel", admin, "{\"version\":" + released.get("version").asLong() + ",\"reason\":\"Changed\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertStock(fixture, "0.251", "0.000");
    }

    private void assertStock(LogFixture fixture, String onHand, String reserved) {
        assertEquals(new BigDecimal(onHand), jdbc.queryForObject(
                "SELECT on_hand_m3 FROM inventory.stock_items WHERE id = ?", BigDecimal.class, fixture.stockId()));
        assertEquals(new BigDecimal(reserved), jdbc.queryForObject(
                "SELECT reserved_m3 FROM inventory.stock_items WHERE id = ?", BigDecimal.class, fixture.stockId()));
    }

    @Test
    void validationAndPermissionFailures() throws Exception {
        TestUser admin = userWithRole("ADMIN");
        TestUser auditor = userWithRole("AUDITOR");
        postJson(BASE, auditor, "{}").andExpect(status().isForbidden());
        postJson(BASE, admin, "{\"draftStep\":3}").andExpect(status().isBadRequest());
        long id = createDraft(admin, "{}").get("id").asLong();
        postJson(BASE + "/" + id + "/inputs", admin, "{}").andExpect(status().isBadRequest());
        postJson(BASE + "/" + id + "/planned-outputs", admin, "{}").andExpect(status().isBadRequest());
        putJson(BASE + "/" + id, admin, "{\"draftStep\":1}").andExpect(status().isBadRequest());
    }

    private JsonNode createDraft(TestUser admin, String body) throws Exception {
        return json(postJson(BASE, admin, body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT")).andReturn());
    }

    private JsonNode addInput(TestUser admin, long order, LogFixture fixture) throws Exception {
        return json(postJson(BASE + "/" + order + "/inputs", admin, inputBody(fixture))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.allocated").value(false))
                .andExpect(jsonPath("$.volumeM3").value(0.251)).andReturn());
    }

    private ResultActions postJson(String path, TestUser who, String body) throws Exception {
        return mvc.perform(post(path).with(user(who.principal())).with(csrf())
                .header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String path, TestUser who, String body) throws Exception {
        return mvc.perform(put(path).with(user(who.principal())).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String action(long version) {
        return "{\"version\":" + version + "}";
    }

    private static String inputBody(LogFixture f) {
        return "{\"logId\":" + f.logId() + "}";
    }

    private static String plannedBody(int quantity, Long version) {
        return """
                {"product":"Planks","grade":"A","lengthM":2.400,"widthMm":150,"thicknessMm":25,"quantity":%d%s}
                """.formatted(quantity, version == null ? "" : ",\"version\":" + version);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private long mill() {
        return jdbc.queryForObject("SELECT id FROM inventory.locations WHERE code = 'MILL-01'", Long.class);
    }

    private TestUser userWithRole(String role) {
        String email = "fr25-" + UUID.randomUUID() + "@test.local";
        long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Processing test user', ?, 'ACTIVE', false) RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ?", id, role);
        return new TestUser(id, (AppUserDetails) userDetails.loadUserByUsername(email));
    }

    private LogFixture log(String logStatus, String stockStatus) {
        String key = UUID.randomUUID().toString();
        Long licence = jdbc.queryForObject("INSERT INTO licence.company_licences (licence_no, status) VALUES (?, 'ACTIVE') RETURNING id",
                Long.class, "LIC-" + key);
        Long permit = jdbc.queryForObject("INSERT INTO licence.felling_permits (permit_no, licence_id, status) VALUES (?, ?, 'ACTIVE') RETURNING id",
                Long.class, "FP-" + key, licence);
        Long work = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, permit_id, status) VALUES (?, ?, 'COMPLETED') RETURNING id",
                Long.class, "WO-" + key, permit);
        Long tree = jdbc.queryForObject("INSERT INTO felling.felled_trees (work_order_id, felled_on) VALUES (?, CURRENT_DATE) RETURNING id",
                Long.class, work);
        long logId = jdbc.queryForObject("""
                INSERT INTO felling.logs (log_no, felled_tree_id, length_m, small_end_cm, large_end_cm,
                                          mid_girth_cm, volume_m3, status)
                VALUES (?, ?, 2.00, 40.0, 40.0, 125.7, 0.251, ?) RETURNING id
                """, Long.class, "LOG-" + key, tree, logStatus);
        Long yard = jdbc.queryForObject("SELECT id FROM inventory.locations WHERE code = 'YARD-01'", Long.class);
        long stockId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items
                    (item_code, item_type, log_id, location_id, on_hand_m3, on_hand_qty, status)
                VALUES (?, 'LOG', ?, ?, 0.251, 1, ?) RETURNING id
                """, Long.class, "STOCK-" + key, logId, yard, stockStatus);
        return new LogFixture(logId, stockId);
    }

    private record LogFixture(long logId, long stockId) {}
    private record TestUser(long id, AppUserDetails principal) {}
}
