package lk.timbertrack.inventory.fr32_stock_take_alerts;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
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
@AutoConfigureEmbeddedDatabase(
        type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class StockTakeApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ObjectMapper json;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    AppUserDetailsService userDetails;

    AppUserDetails maker;
    AppUserDetails checker;
    AppUserDetails auditor;

    @BeforeEach
    void setUpUsers() {
        maker = createUserWithRole("fr32-maker@test.local", "YARD_MANAGER");
        checker = createUserWithRole("fr32-checker@test.local", "YARD_MANAGER");
        auditor = createUserWithRole("fr32-auditor@test.local", "AUDITOR");
    }

    private AppUserDetails createUserWithRole(String email, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'FR32 Test User', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ?", id);
        jdbc.update(
                "INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? ON CONFLICT DO NOTHING",
                id,
                roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void fullStockTakeWorkflowMakerCheckerAndAlerts() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long locationId = jdbc.queryForObject(
                "INSERT INTO inventory.locations (code, name, type, active) VALUES (?, ?, 'YARD', true) RETURNING id",
                Long.class,
                "LOC-" + suffix,
                "Main Yard " + suffix);

        Long lowStockItemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items
                    (item_code, item_type, grade, location_id, on_hand_m3, reserved_m3, min_threshold_m3, status)
                VALUES (?, 'SAWN_TIMBER', 'A', ?, 4.500, 1.000, 10.000, 'LOW_STOCK')
                RETURNING id
                """, Long.class, "ITM-LOW-" + suffix, locationId);

        // 1. Validation check on create
        mvc.perform(post("/api/v1/inventory/stock-take/records")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // 2. Permission check (AUDITOR cannot create)
        mvc.perform(post("/api/v1/inventory/stock-take/records")
                        .with(user(auditor))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locationId\":" + locationId + ",\"countDate\":\"2026-12-16\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // 3. Create OPEN session
        JsonNode session = read(mvc.perform(post("/api/v1/inventory/stock-take/records")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locationId\":" + locationId + ",\"countDate\":\"2026-12-16\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn());
        long sessionId = session.get("id").asLong();

       // 4. Cannot submit an empty session
        mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/submit")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // 5. Add count with variance (system 4.500 vs physical 3.750 => -0.750 m3)
        JsonNode count = read(mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/counts")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":" + lowStockItemId + ",\"physicalM3\":3.750}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.varianceM3").value(-0.75))
                .andExpect(jsonPath("$.status").value("VARIANCE"))
                .andReturn());
        long countId = count.get("id").asLong();

        // 6. Submit session (OPEN -> SUBMITTED)
        JsonNode submitted = read(mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/submit")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn());
        long submittedVersion = submitted.get("version").asLong();

        // 7. Cannot edit or add counts after SUBMITTED
        mvc.perform(put("/api/v1/inventory/stock-take/records/" + sessionId)
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"countDate\":\"2026-12-17\",\"version\":" + submittedVersion + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/counts")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":" + lowStockItemId + ",\"physicalM3\":3.750}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // 8. BR-07 Maker-checker: maker cannot approve own session
        mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/approve")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + submittedVersion + "}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // 9. Checker approves -> APPROVED + auto-creates stock adjustment for variance
        mvc.perform(post("/api/v1/inventory/stock-take/records/" + sessionId + "/approve")
                        .with(user(checker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + submittedVersion + ",\"reason\":\"Verified physical count\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        Long adjustmentId = jdbc.queryForObject(
                "SELECT adjustment_id FROM inventory.stock_take_counts WHERE id = ?",
                Long.class,
                countId);
        assertThat(adjustmentId).isNotNull();

        // 10. Alerts endpoint returns low stock item & variance alert
        mvc.perform(get("/api/v1/inventory/stock-take/alerts")
                        .param("locationId", String.valueOf(locationId))
                        .with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lowStockCount").value(1))
                .andExpect(jsonPath("$.varianceAlertCount").value(1))
                .andExpect(jsonPath("$.lowStockItems[0].itemId").value(lowStockItemId))
                .andExpect(jsonPath("$.varianceAlerts[0].countId").value(countId));
    }

    private JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }
}

