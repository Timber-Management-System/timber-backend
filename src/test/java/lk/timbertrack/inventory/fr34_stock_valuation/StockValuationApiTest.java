package lk.timbertrack.inventory.fr34_stock_valuation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import java.math.BigDecimal;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import lk.timbertrack.core.time.CompanyClock;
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
class StockValuationApiTest {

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

    @BeforeEach
    void setUp() {
        String email = "fr34-maker@test.local";

        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users
                    (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'FR34 Test User', ?, 'ACTIVE', false)
                ON CONFLICT (email)
                DO UPDATE SET full_name = EXCLUDED.full_name
                RETURNING id
                """,
                Long.class,
                email,
                passwordEncoder.encode("Password-2026"));

        jdbc.update("""
                INSERT INTO auth.user_roles (user_id, role_id)
                SELECT ?, id FROM auth.roles WHERE code = 'ADMIN'
                ON CONFLICT DO NOTHING
                """, id);

        maker = (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void createAndReadStockValuationSnapshot() throws Exception {

        String itemCode = "FR34-" +
                UUID.randomUUID().toString().substring(0, 8);

        Long itemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items
                    (item_code, on_hand_m3, unit_cost)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                itemCode,
                new BigDecimal("12.500"),
                new BigDecimal("250.00"));

        MvcResult postResult = mvc.perform(
                post("/api/v1/inventory/stock-valuation/snapshots")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.snapshotDate").exists())
                .andExpect(jsonPath("$.items").isNumber())
                .andExpect(jsonPath("$.itemsWithoutCost").isNumber())
                .andExpect(jsonPath("$.totalValueLkr").exists())
                .andReturn();

        JsonNode summary = json.readTree(
                postResult.getResponse().getContentAsString());

        assertThat(summary.get("items").asLong()).isGreaterThan(0);

        Long snapshotId = jdbc.queryForObject("""
                SELECT id
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ? AND item_id = ?
                """,
                Long.class,
                CompanyClock.today(),
                itemId);

        assertThat(snapshotId).isNotNull();

        BigDecimal quantity = jdbc.queryForObject("""
                SELECT quantity_m3
                FROM inventory.stock_valuation_snapshots
                WHERE id = ?
                """,
                BigDecimal.class,
                snapshotId);

        BigDecimal unitCost = jdbc.queryForObject("""
                SELECT unit_cost
                FROM inventory.stock_valuation_snapshots
                WHERE id = ?
                """,
                BigDecimal.class,
                snapshotId);

        BigDecimal value = jdbc.queryForObject("""
                SELECT value_lkr
                FROM inventory.stock_valuation_snapshots
                WHERE id = ?
                """,
                BigDecimal.class,
                snapshotId);

        assertThat(quantity).isEqualByComparingTo("12.500");
        assertThat(unitCost).isEqualByComparingTo("250.00");
        assertThat(value).isEqualByComparingTo("3125.00");

        mvc.perform(
                get("/api/v1/inventory/stock-valuation")
                        .param("itemId", itemId.toString())
                        .with(user(maker)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].itemId").value(itemId));

        mvc.perform(
                get("/api/v1/inventory/stock-valuation/" + snapshotId)
                        .with(user(maker)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(snapshotId))
                .andExpect(jsonPath("$.itemId").value(itemId))
                .andExpect(jsonPath("$.valueLkr").value(3125.0));
    }

    @Test
    void auditorCanReadButCannotCreateStockValuationSnapshot() throws Exception {

        String email = "fr34-auditor@test.local";

        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users
                    (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'FR34 Auditor', ?, 'ACTIVE', false)
                ON CONFLICT (email)
                DO UPDATE SET full_name = EXCLUDED.full_name
                RETURNING id
                """,
                Long.class,
                email,
                passwordEncoder.encode("Password-2026"));

        jdbc.update(
                "DELETE FROM auth.user_roles WHERE user_id = ?",
                id);

        jdbc.update("""
                INSERT INTO auth.user_roles (user_id, role_id)
                SELECT ?, id FROM auth.roles WHERE code = 'AUDITOR'
                """, id);

        AppUserDetails auditor =
                (AppUserDetails) userDetails.loadUserByUsername(email);

        mvc.perform(
                get("/api/v1/inventory/stock-valuation")
                        .with(user(auditor)))
                .andExpect(status().isOk());

        mvc.perform(
                post("/api/v1/inventory/stock-valuation/snapshots")
                        .with(user(auditor))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void unauthenticatedUserCannotAccessStockValuation() throws Exception {

        mvc.perform(
                get("/api/v1/inventory/stock-valuation"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

        mvc.perform(
                post("/api/v1/inventory/stock-valuation/snapshots")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void snapshotIncludesStockItemWithoutUnitCost() throws Exception {

        String itemCode = "FR34-NULL-" +
                UUID.randomUUID().toString().substring(0, 8);

        Long itemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items
                    (item_code, on_hand_m3, unit_cost)
                VALUES (?, ?, NULL)
                RETURNING id
                """,
                Long.class,
                itemCode,
                new BigDecimal("5.000"));

        MvcResult result = mvc.perform(
                post("/api/v1/inventory/stock-valuation/snapshots")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsWithoutCost").isNumber())
                .andReturn();

        JsonNode summary = json.readTree(
                result.getResponse().getContentAsString());

        assertThat(summary.get("itemsWithoutCost").asLong())
                .isGreaterThanOrEqualTo(1);

        JsonNode snapshot = jdbc.queryForObject("""
                SELECT json_build_object(
                    'unitCost', unit_cost,
                    'valueLkr', value_lkr
                )::text
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ? AND item_id = ?
                """,
                (rs, rowNum) -> {
                    try {
                        return json.readTree(rs.getString(1));
                    } catch (Exception ex) {
                        throw new IllegalStateException(ex);
                    }
                },
                CompanyClock.today(),
                itemId);

        assertThat(snapshot).isNotNull();
        assertThat(snapshot.get("unitCost").isNull()).isTrue();
        assertThat(snapshot.get("valueLkr").decimalValue())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void repeatedSnapshotRequestRefreshesExistingRow() throws Exception {

        String itemCode = "FR34-DUP-" +
                UUID.randomUUID().toString().substring(0, 8);

        Long itemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items
                    (item_code, on_hand_m3, unit_cost)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                itemCode,
                new BigDecimal("3.000"),
                new BigDecimal("100.00"));

        for (int i = 0; i < 2; i++) {
            mvc.perform(
                    post("/api/v1/inventory/stock-valuation/snapshots")
                            .with(user(maker))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ?
                  AND item_id = ?
                """,
                Integer.class,
                CompanyClock.today(),
                itemId);

        assertThat(count).isEqualTo(1);

        jdbc.update("""
                UPDATE inventory.stock_items
                SET on_hand_m3 = ?, unit_cost = ?
                WHERE id = ?
                """,
                new BigDecimal("4.000"),
                new BigDecimal("125.00"),
                itemId);

        mvc.perform(
                post("/api/v1/inventory/stock-valuation/snapshots")
                        .with(user(maker))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        Integer updatedCount = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ?
                  AND item_id = ?
                """,
                Integer.class,
                CompanyClock.today(),
                itemId);

        assertThat(updatedCount).isEqualTo(1);

        BigDecimal updatedQuantity = jdbc.queryForObject("""
                SELECT quantity_m3
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ? AND item_id = ?
                """,
                BigDecimal.class,
                CompanyClock.today(),
                itemId);

        BigDecimal updatedValue = jdbc.queryForObject("""
                SELECT value_lkr
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ? AND item_id = ?
                """,
                BigDecimal.class,
                CompanyClock.today(),
                itemId);

        assertThat(updatedQuantity).isEqualByComparingTo("4.000");
        assertThat(updatedValue).isEqualByComparingTo("500.00");
    }
}
