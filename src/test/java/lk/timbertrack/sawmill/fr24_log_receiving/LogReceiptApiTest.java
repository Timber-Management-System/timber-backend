package lk.timbertrack.sawmill.fr24_log_receiving;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class LogReceiptApiTest {

    private static final String BASE = "/api/v1/sawmill/log-receiving";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired AppUserDetailsService userDetails;
    @Autowired ObjectMapper mapper;

    @Test
    void receiptLifecycleThroughPhysicalConfirmation() throws Exception {
        Fixture fixture = arrivedDelivery();
        AppUserDetails officer = userWithRole("ADMIN");
        String body = "{\"tripId\":" + fixture.tripId() + ",\"yardLocationId\":" + fixture.yardId() + "}";

        MvcResult created = mvc.perform(post(BASE)
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.logsExpected").value(1))
                .andExpect(jsonPath("$.totalLogs").value(0))
                .andReturn();
        long receiptId = json(created).get("id").asLong();

        mvc.perform(get(BASE).param("tripId", String.valueOf(fixture.tripId())).with(user(officer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));

        String add = "{\"logId\":" + fixture.logId() + "}";
        MvcResult added = mvc.perform(post(BASE + "/" + receiptId + "/lines")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(add))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.logId").value(fixture.logId()))
                .andExpect(jsonPath("$.voided").value(false))
                .andReturn();

        JsonNode line = json(added);
        long lineId = line.get("id").asLong();
        long lineVersion = line.get("version").asLong();

        MvcResult receipt = mvc.perform(get(BASE + "/" + receiptId).with(user(officer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.totalLogs").value(1))
                .andExpect(jsonPath("$.totalM3").value(0.251))
                .andReturn();
        long version = json(receipt).get("version").asLong();

        mvc.perform(post(BASE + "/" + receiptId + "/lines")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(add))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_CONFLICT"));

        mvc.perform(put(BASE + "/" + receiptId).with(user(officer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + (version + 1) + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        mvc.perform(post(BASE + "/" + receiptId + "/confirm")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + (version + 1) + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        mvc.perform(post(BASE + "/" + receiptId + "/lines/" + lineId + "/void")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + lineVersion + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voided").value(true));

        mvc.perform(get(BASE + "/" + receiptId + "/lines").with(user(officer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        MvcResult pending = mvc.perform(get(BASE + "/" + receiptId).with(user(officer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalLogs").value(0)).andReturn();
        mvc.perform(post(BASE + "/" + receiptId + "/confirm")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + json(pending).get("version").asLong() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertEquals(Boolean.TRUE, jdbc.queryForObject(
                "SELECT voided FROM sawmill.log_receipt_lines WHERE id = ?", Boolean.class, lineId));
        assertNull(jdbc.queryForObject(
                "SELECT void_reason FROM sawmill.log_receipt_lines WHERE id = ?", String.class, lineId));
        assertEquals("IN_TRANSIT", jdbc.queryForObject(
                "SELECT status FROM felling.logs WHERE id = ?", String.class, fixture.logId()));

        // A removed log can be scanned again without deleting the historical receipt line.
        MvcResult rescanned = mvc.perform(post(BASE + "/" + receiptId + "/lines")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(add))
                .andExpect(status().isCreated()).andReturn();
        long currentVersion = json(mvc.perform(get(BASE + "/" + receiptId).with(user(officer)))
                .andExpect(status().isOk()).andReturn()).get("version").asLong();
        String confirmKey = UUID.randomUUID().toString();
        MvcResult confirmed = mvc.perform(post(BASE + "/" + receiptId + "/confirm")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", confirmKey)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + currentVersion + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalLogs").value(1))
                .andExpect(jsonPath("$.totalM3").value(0.251))
                .andExpect(jsonPath("$.receivedAt").isNotEmpty()).andReturn();

        long confirmedVersion = json(confirmed).get("version").asLong();
        mvc.perform(get(BASE + "/" + receiptId).with(user(officer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(get(BASE + "/" + receiptId + "/lines").with(user(officer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        // New confirmation, header changes and line mutations are blocked.
        mvc.perform(post(BASE + "/" + receiptId + "/confirm")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + confirmedVersion + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        mvc.perform(put(BASE + "/" + receiptId).with(user(officer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + confirmedVersion + "}"))
                .andExpect(status().isConflict());
        mvc.perform(post(BASE + "/" + receiptId + "/lines")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(add))
                .andExpect(status().isConflict());
        JsonNode activeLine = json(rescanned);
        mvc.perform(post(BASE + "/" + receiptId + "/lines/" + activeLine.get("id").asLong() + "/void")
                        .with(user(officer)).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + activeLine.get("version").asLong() + "}"))
                .andExpect(status().isConflict());

        assertEquals("IN_TRANSIT", jdbc.queryForObject(
                "SELECT status FROM felling.logs WHERE id = ?", String.class, fixture.logId()));
        assertEquals(0L, jdbc.queryForObject(
                "SELECT count(*) FROM inventory.stock_items WHERE log_id = ?", Long.class, fixture.logId()));
    }

    @Test
    void rejectsMissingRequiredFields() throws Exception {
        mvc.perform(post(BASE).with(user(userWithRole("ADMIN"))).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void auditorCannotCreateReceipt() throws Exception {
        mvc.perform(post(BASE).with(user(userWithRole("AUDITOR"))).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tripId\":1,\"yardLocationId\":1}"))
                .andExpect(status().isForbidden());
    }

    private AppUserDetails userWithRole(String role) {
        String email = "fr24-" + UUID.randomUUID() + "@test.local";
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Receiving test user', ?, 'ACTIVE', false) RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ?", id, role);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    private Fixture arrivedDelivery() {
        String key = UUID.randomUUID().toString();
        Long licence = jdbc.queryForObject(
                "INSERT INTO licence.company_licences (licence_no, status) VALUES (?, 'ACTIVE') RETURNING id",
                Long.class, "LIC-" + key);
        Long permit = jdbc.queryForObject(
                "INSERT INTO licence.felling_permits (permit_no, licence_id, status) VALUES (?, ?, 'ACTIVE') RETURNING id",
                Long.class, "FP-" + key, licence);
        Long work = jdbc.queryForObject(
                "INSERT INTO felling.work_orders (wo_no, permit_id, status) VALUES (?, ?, 'COMPLETED') RETURNING id",
                Long.class, "WO-" + key, permit);
        Long tree = jdbc.queryForObject(
                "INSERT INTO felling.felled_trees (work_order_id, felled_on) VALUES (?, CURRENT_DATE) RETURNING id",
                Long.class, work);
        Long log = jdbc.queryForObject("""
                INSERT INTO felling.logs (log_no, felled_tree_id, length_m, small_end_cm, large_end_cm,
                                          mid_girth_cm, volume_m3, status)
                VALUES (?, ?, 2.00, 40.0, 40.0, 125.7, 0.251, 'IN_TRANSIT') RETURNING id
                """, Long.class, "LOG-" + key, tree);
        Long trip = jdbc.queryForObject(
                "INSERT INTO transport.trips (trip_no, status, arrived_at) VALUES (?, 'DELIVERED', now()) RETURNING id",
                Long.class, "TRP-" + key);
        jdbc.update("INSERT INTO transport.trip_logs (trip_id, log_id, volume_m3) VALUES (?, ?, 0.251)", trip, log);
        Long yard = jdbc.queryForObject("SELECT id FROM inventory.locations WHERE code = 'YARD-01'", Long.class);
        return new Fixture(trip, log, yard);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private record Fixture(long tripId, long logId, long yardId) {
    }
}
