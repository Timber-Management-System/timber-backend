package lk.timbertrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lk.timbertrack.core.config.AppProperties;
import lk.timbertrack.core.dev.DevDataSeeder;
import lk.timbertrack.useraccess.fr01_authentication.service.FirstAdminBootstrap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The real browser sign-in: XSRF-TOKEN cookie, then login, then the tms_session cookie.
 *
 * <p>This class has its own Spring context (the property below), and no test in it may use {@code .with(csrf())}.
 * Spring Security's {@code csrf()} test helper replaces the app's cookie CSRF store with a session store for the
 * rest of the context's life, so in a shared context this test would fail whenever such a test ran first.
 * The dev accounts, the first-admin bootstrap and My profile / Active sessions are tested here for the same reason:
 * they need the real sign-in with cookies.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
@TestPropertySource(properties = {"timbertrack.test.context=session-cookie-sign-in",
        "timbertrack.security.login-attempts-per-minute=1000", "timbertrack.cors.allow-localhost=true"})
class SessionCookieSignInIntegrationTest {

    private static final String DEV_PASSWORD = "Dev-Admin-Password-2026";
    private static final String CHROME_WINDOWS =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36";
    private static final String CHROME_ANDROID =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppProperties props;
    @Autowired
    ObjectMapper json;

    @Test
    void signInWithSessionCookie() throws Exception {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES ('cookie-maker@test.local', 'Test user', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'ADMIN' "
                + "ON CONFLICT DO NOTHING", id);

        MvcResult csrfResult = mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
        Cookie xsrf = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .content("{\"email\":\"cookie-maker@test.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .content("{\"email\":\"COOKIE-MAKER@test.local\",\"password\":\"Password-2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
                .andReturn();
        Cookie session = login.getResponse().getCookie("tms_session");
        assertThat(session).isNotNull();

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("cookie-maker@test.local"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cookie-maker@test.local\",\"password\":\"Password-2026\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void devAccountsSignInForEveryRoleAndAreRepairedOnStart() throws Exception {
        devSeeder().run(null);

        Cookie admin = signIn("admin@timbertrack.local", DEV_PASSWORD, CHROME_WINDOWS);
        assertThat(admin).isNotNull();
        mvc.perform(get("/api/v1/auth/me").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.permissions.length()").value(40))
                .andExpect(jsonPath("$.mustChangePassword").value(false));
        assertThat(signIn("DEV-CHECKER", DEV_PASSWORD, CHROME_WINDOWS)).as("checker signs in by employee ID").isNotNull();

        // One account per active staff role, each with that role.
        List<String> roles = jdbc.queryForList(
                "SELECT code FROM auth.roles WHERE active AND code NOT IN ('ADMIN', 'CUSTOMER') ORDER BY code", String.class);
        assertThat(roles).contains("FORESTRY_SUPERVISOR", "FIELD_TEAM", "ACCOUNTANT");
        for (String role : roles) {
            Cookie c = signIn(role.toLowerCase(Locale.ROOT).replace('_', '-') + "@timbertrack.local", DEV_PASSWORD, CHROME_WINDOWS);
            assertThat(c).as(role).isNotNull();
            mvc.perform(get("/api/v1/auth/me").cookie(c)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value(role));
        }

        // The portal customer is linked to its customer account.
        Cookie customer = signIn("customer@timbertrack.local", DEV_PASSWORD, CHROME_WINDOWS);
        assertThat(customer).isNotNull();
        mvc.perform(get("/api/v1/portal/account").cookie(customer)).andExpect(status().isOk());

        // Someone locked the shared admin, set MFA up on it and changed its password: the next start puts it back.
        Long adminId = jdbc.queryForObject("SELECT id FROM auth.users WHERE email = 'admin@timbertrack.local'", Long.class);
        jdbc.update("""
                UPDATE auth.users SET status = 'LOCKED', failed_count = 5, locked_until = now() + interval '1 hour',
                       must_change_password = true, password_hash = ? WHERE id = ?
                """, passwordEncoder.encode("Other-Password-1"), adminId);
        jdbc.update("INSERT INTO auth.user_mfa (user_id, secret_enc, enabled, enrolled_at) VALUES (?, '\\x00'::bytea, true, now())",
                adminId);
        assertThat(signIn("admin@timbertrack.local", DEV_PASSWORD, CHROME_WINDOWS)).isNull();

        devSeeder().run(null);
        Cookie repaired = signIn("admin@timbertrack.local", DEV_PASSWORD, CHROME_WINDOWS);
        assertThat(repaired).as("the admin signs in again after a restart").isNotNull();
        mvc.perform(get("/api/v1/auth/me").cookie(repaired)).andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaEnabled").value(false))
                .andExpect(jsonPath("$.mustChangePassword").value(false));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth.users WHERE email = 'admin@timbertrack.local'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void firstAdminIsCreatedOnlyWhenThereIsNoActiveAdmin() throws Exception {
        List<Long> admins = jdbc.queryForList("""
                SELECT u.id FROM auth.users u JOIN auth.user_roles ur ON ur.user_id = u.id
                  JOIN auth.roles r ON r.id = ur.role_id AND r.code = 'ADMIN'
                 WHERE u.status = 'ACTIVE'
                """, Long.class);
        try {
            for (Long admin : admins) {
                jdbc.update("UPDATE auth.users SET status = 'DEACTIVATED' WHERE id = ?", admin);
            }
            // A weak password is refused.
            bootstrap("first-admin@test.local", "short").run(null);
            assertThat(count("first-admin@test.local")).isZero();

            bootstrap("first-admin@test.local", "First-Admin-2026!").run(null);
            Cookie first = signIn("first-admin@test.local", "First-Admin-2026!", CHROME_WINDOWS);
            assertThat(first).isNotNull();
            mvc.perform(get("/api/v1/auth/me").cookie(first)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.role").value("ADMIN"))
                    .andExpect(jsonPath("$.mustChangePassword").value(true));
            // The password has to be changed before anything else works.
            mvc.perform(get("/api/v1/users").cookie(first)).andExpect(status().isForbidden());

            // With an active admin it does nothing.
            bootstrap("second-admin@test.local", "Second-Admin-2026!").run(null);
            assertThat(count("second-admin@test.local")).isZero();
        } finally {
            jdbc.update("UPDATE auth.users SET status = 'DEACTIVATED' WHERE email = 'first-admin@test.local'");
            for (Long admin : admins) {
                jdbc.update("UPDATE auth.users SET status = 'ACTIVE' WHERE id = ?", admin);
            }
        }
    }

    @Test
    void myProfileAndActiveSessions() throws Exception {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required, employee_id, site_team)
                VALUES ('profile-user@test.local', 'Profile User', ?, 'ACTIVE', false, 'EMP-PROF-1', 'Hiniduma')
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, passwordEncoder.encode("Password-2026!"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'FIELD_TEAM' "
                + "ON CONFLICT DO NOTHING", id);
        Cookie laptop = signIn("profile-user@test.local", "Password-2026!", CHROME_WINDOWS);
        Cookie phone = signIn("profile-user@test.local", "Password-2026!", CHROME_ANDROID);
        assertThat(laptop).isNotNull();
        assertThat(phone).isNotNull();
        Cookie xsrf = mvc.perform(get("/api/v1/auth/csrf").cookie(laptop)).andReturn().getResponse().getCookie("XSRF-TOKEN");

        mvc.perform(get("/api/v1/auth/me/profile").cookie(laptop)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Profile User"))
                .andExpect(jsonPath("$.employeeId").value("EMP-PROF-1"))
                .andExpect(jsonPath("$.role").value("FIELD_TEAM"))
                .andExpect(jsonPath("$.siteTeam").value("Hiniduma"))
                .andExpect(jsonPath("$.mobile").value(""))
                .andExpect(jsonPath("$.notify.inApp").value(true))
                .andExpect(jsonPath("$.notify.sms").value(false));

        mvc.perform(put("/api/v1/auth/me/profile").cookie(laptop, xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("mobile", "+94 77 123 4567", "language", "si",
                                "notify", Map.of("inApp", true, "email", false, "sms", true)))))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/me/profile").cookie(laptop)).andExpect(status().isOk())
                .andExpect(jsonPath("$.mobile").value("+94 77 123 4567"))
                .andExpect(jsonPath("$.language").value("si"))
                .andExpect(jsonPath("$.notify.email").value(false))
                .andExpect(jsonPath("$.notify.sms").value(true));
        mvc.perform(put("/api/v1/auth/me/profile").cookie(laptop, xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("mobile", "call me", "language", "fr",
                                "notify", Map.of("inApp", true, "email", true, "sms", false)))))
                .andExpect(status().isBadRequest());

        // Both devices are listed, this one first; the id is not the session cookie value.
        JsonNode list = json.readTree(mvc.perform(get("/api/v1/auth/sessions").cookie(laptop)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(list).hasSize(2);
        assertThat(list.get(0).get("current").asBoolean()).isTrue();
        assertThat(list.get(0).get("device").asText()).isEqualTo("Chrome · Windows");
        assertThat(list.get(1).get("device").asText()).isEqualTo("Chrome · Android");
        assertThat(list.get(1).get("id").asText()).isNotEqualTo(phone.getValue()).hasSize(24);

        // This device is not ended here; the other one is, and its cookie stops working.
        mvc.perform(post("/api/v1/auth/sessions/{id}/sign-out", list.get(0).get("id").asText()).cookie(laptop, xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/sessions/{id}/sign-out", list.get(1).get("id").asText()).cookie(laptop, xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/me").cookie(phone)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/sessions").cookie(laptop)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/v1/auth/sessions/{id}/sign-out", "nope").cookie(laptop, xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())).andExpect(status().isNotFound());
    }

    @Test
    void devFrontendOnAnyLocalhostPortCanSignIn() throws Exception {
        devSeeder().run(null);
        for (String origin : List.of("http://localhost:3001", "http://127.0.0.1:3000")) {
            Cookie xsrf = mvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
            mvc.perform(post("/api/v1/auth/login").header(HttpHeaders.ORIGIN, origin).contentType(MediaType.APPLICATION_JSON)
                            .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                            .content(json.writeValueAsString(Map.of("identifier", "admin@timbertrack.local", "password", DEV_PASSWORD))))
                    .andExpect(status().isOk());
        }
        Cookie xsrf = mvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/v1/auth/login").header(HttpHeaders.ORIGIN, "http://evil.example").contentType(MediaType.APPLICATION_JSON)
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .content(json.writeValueAsString(Map.of("identifier", "admin@timbertrack.local", "password", DEV_PASSWORD))))
                .andExpect(status().isForbidden());
    }

    /** The browser sign-in: CSRF cookie, then POST /auth/login. Returns the tms_session cookie, or null when refused. */
    private Cookie signIn(String identifier, String password, String userAgent) throws Exception {
        Cookie xsrf = mvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()).header(HttpHeaders.USER_AGENT, userAgent)
                        .content(json.writeValueAsString(Map.of("identifier", identifier, "password", password))))
                .andReturn();
        return login.getResponse().getStatus() == 200 ? login.getResponse().getCookie("tms_session") : null;
    }

    private DevDataSeeder devSeeder() {
        AppProperties.Dev dev = new AppProperties.Dev("admin@timbertrack.local", DEV_PASSWORD, true, true);
        return new DevDataSeeder(jdbc, passwordEncoder,
                new AppProperties(props.cors(), props.security(), props.files(), dev, props.bootstrap()));
    }

    private FirstAdminBootstrap bootstrap(String email, String password) {
        return new FirstAdminBootstrap(jdbc, passwordEncoder, new AppProperties(props.cors(), props.security(), props.files(),
                props.dev(), new AppProperties.Bootstrap(email, password)));
    }

    private int count(String email) {
        return jdbc.queryForObject("SELECT count(*) FROM auth.users WHERE email = ?", Integer.class, email);
    }
}
