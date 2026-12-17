package lk.timbertrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Starts the whole app on an embedded PostgreSQL 16 (no Docker needed), runs every Flyway migration and checks
 * the platform behaviour every FR relies on. Add your own FR tests next to this one (docs/08-testing.md).
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class ApplicationIntegrationTest {

    @Autowired
    private lk.timbertrack.core.reference.ReferenceGenerator references;

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    ObjectMapper json;
    @Autowired
    ApplicationContext context;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppUserDetailsService userDetails;

    AppUserDetails maker;
    AppUserDetails checker;

    @BeforeEach
    void users() {
        maker = adminUser("maker@test.local");
        checker = adminUser("checker@test.local");
    }

    private AppUserDetails adminUser(String email) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Test user', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'ADMIN' ON CONFLICT DO NOTHING", id);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void everyRepositoryMatchesItsTable() {
        Map<String, BaseRepository> repositories = context.getBeansOfType(BaseRepository.class);
        assertThat(repositories).hasSizeGreaterThan(100);
        repositories.forEach((name, repository) -> repository.findAll(PageRequest.of(0, 1)));
    }

    @Test
    void createListUpdateAndVersionConflict() throws Exception {
        String code = "T" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        JsonNode created = read(mvc.perform(post("/api/v1/procurement/suppliers").with(user(maker)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierCode\":\"" + code + "\",\"name\":\"Test supplier\",\"paymentTermsDays\":30}"))
                .andExpect(status().isCreated()).andReturn());
        long id = created.get("id").asLong();
        assertThat(created.get("version").asLong()).isZero();
        assertThat(created.get("status").asText()).isEqualTo("PENDING");

        mvc.perform(get("/api/v1/procurement/suppliers").param("q", code.toLowerCase()).param("pageSize", "500").with(user(maker)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(100));

        mvc.perform(put("/api/v1/procurement/suppliers/" + id).with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contactName\":\"Updated\",\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.name").value("Test supplier"));

        mvc.perform(put("/api/v1/procurement/suppliers/" + id).with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contactName\":\"Stale\",\"version\":0}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        Integer audits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'procurement.suppliers' AND entity_id = ?", Integer.class, id);
        assertThat(audits).isEqualTo(2);
    }

    @Test
    void validationAndErrorsUseOneBody() throws Exception {
        mvc.perform(post("/api/v1/master-data/species").with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").exists())
                .andExpect(jsonPath("$.traceId").exists());
        mvc.perform(get("/api/v1/master-data/species/999999").with(user(maker))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/master-data/species")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void deleteIsNeverAllowed() throws Exception {
        mvc.perform(delete("/api/v1/master-data/species/1").with(user(maker)).with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("DELETE_NOT_ALLOWED"));
    }

    @Test
    void permissionsAreChecked() throws Exception {
        AppUserDetails auditor = adminUser("auditor@test.local");
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ?", auditor.getId());
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'AUDITOR'", auditor.getId());
        AppUserDetails readOnly = (AppUserDetails) userDetails.loadUserByUsername("auditor@test.local");
        mvc.perform(get("/api/v1/procurement/suppliers").with(user(readOnly))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/procurement/suppliers").with(user(readOnly)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierCode\":\"NOPE\",\"name\":\"x\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void workflowAndMakerChecker() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        JsonNode licence = read(mvc.perform(post("/api/v1/licence-permit/licences").with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"licenceNumber\":\"LIC-" + suffix + "\",\"licenceType\":\"TIMBER_DEALER\",\"issuingAuthority\":\"Forest Department\","
                        + "\"issueDate\":\"2026-01-01\",\"expiryDate\":\"2030-12-31\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("active")).andReturn());
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "WF-" + suffix, "Site " + suffix);
        jdbc.update("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'Lot 1')", site);
        jdbc.update("INSERT INTO admin.species (code, common_name) VALUES (?, ?)", "WF" + suffix.toUpperCase(), "Teak " + suffix);
        String today = lk.timbertrack.core.time.CompanyClock.today().toString();
        JsonNode permit = read(mvc.perform(post("/api/v1/licence-permit/felling-permits").with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"permitNo\":\"FP-" + suffix + "\",\"licenceNo\":\"LIC-" + suffix + "\",\"issuedBy\":\"Forest Department\","
                        + "\"validFrom\":\"" + today + "\",\"validUntil\":\"2030-06-30\",\"site\":\"Site " + suffix + "\",\"lots\":[\"Lot 1\"],"
                        + "\"species\":[\"Teak " + suffix + "\"],\"quotaType\":\"VOLUME\",\"quotaM3\":120.5,\"draft\":false}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn());
        String base = "/api/v1/licence-permit/felling-permits/" + permit.get("id").asLong();

        mvc.perform(post(base + "/approve").with(user(maker)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
        mvc.perform(post(base + "/approve").with(user(checker)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE")).andExpect(jsonPath("$.approvedBy").value(checker.getId()));
        mvc.perform(get(base).with(user(maker))).andExpect(status().isOk()).andExpect(jsonPath("$.lots.length()").value(1));
    }

    @Test
    void referenceNumbersAreGenerated() {
        // PFX-yyyy-nnnnnn, one sequence per prefix and year, never repeated.
        String year = String.valueOf(lk.timbertrack.core.time.CompanyClock.today().getYear());
        String first = references.next("REFTEST");
        String second = references.next("REFTEST");
        assertThat(first).matches("REFTEST-" + year + "-\\d{6}");
        assertThat(second).matches("REFTEST-" + year + "-\\d{6}").isNotEqualTo(first);
        assertThat(Long.parseLong(second.substring(second.lastIndexOf('-') + 1)))
                .isGreaterThan(Long.parseLong(first.substring(first.lastIndexOf('-') + 1)));
    }

    @Test
    void idempotencyKeyReplaysTheFirstResponse() throws Exception {
        String key = UUID.randomUUID().toString();
        String body = "{\"supplierCode\":\"IDEM-" + key.substring(0, 6) + "\",\"name\":\"Once\"}";
        JsonNode first = read(mvc.perform(post("/api/v1/procurement/suppliers").header("Idempotency-Key", key).with(user(maker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn());
        JsonNode second = read(mvc.perform(post("/api/v1/procurement/suppliers").header("Idempotency-Key", key).with(user(maker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn());
        assertThat(second.get("id").asLong()).isEqualTo(first.get("id").asLong());
        mvc.perform(post("/api/v1/procurement/suppliers").header("Idempotency-Key", key).with(user(maker)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"supplierCode\":\"OTHER\",\"name\":\"Other\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

  @Test
    void traceabilityEndpointIsImplementedAndValidatesQuery() throws Exception {
        mvc.perform(get("/api/v1/inventory/traceability/search").with(user(maker)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void signInWithSessionCookie() throws Exception {
        MvcResult csrfResult = mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
        Cookie xsrf = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .content("{\"email\":\"maker@test.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .content("{\"email\":\"MAKER@test.local\",\"password\":\"Password-2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
                .andReturn();
        Cookie session = login.getResponse().getCookie("tms_session");
        assertThat(session).isNotNull();

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("maker@test.local"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"maker@test.local\",\"password\":\"Password-2026\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    private JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }
}
