package lk.timbertrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
@TestPropertySource(properties = "timbertrack.test.context=session-cookie-sign-in")
class SessionCookieSignInIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;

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
}
