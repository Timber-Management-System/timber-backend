package lk.timbertrack.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Base class for FR integration tests: the whole application on an embedded PostgreSQL 16 (no Docker), Flyway
 * migrations and seed data applied, and helpers to call the API as a signed-in user of a given role.
 *
 * <pre>
 * long me = signInAs("COMPLIANCE");
 * JsonNode permit = body(call(postJson("/api/v1/licence-permit/felling-permits", "{...}")).andExpect(status().isCreated()));
 * </pre>
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected AppUserDetailsService userDetails;
    @MockitoBean
    protected JavaMailSender mailSender;

    private AppUserDetails current;

    /** Creates an ACTIVE user with the role (a role code from auth.roles) and signs in as them. Returns the user id. */
    protected long signInAs(String roleCode) {
        long id = createUser(roleCode);
        signInAsUser(id);
        return id;
    }

    /** Signs in as an existing user. */
    protected void signInAsUser(long userId) {
        String email = jdbc.queryForObject("SELECT email FROM auth.users WHERE id = ?", String.class, userId);
        current = (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    /** An ACTIVE user with a unique e-mail and the role. */
    protected long createUser(String roleCode) {
        String email = roleCode.toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, password_changed)
                VALUES (?, ?, 'not-used', 'ACTIVE', now()) RETURNING id
                """, Long.class, email, "Test " + roleCode);
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ?", id, roleCode);
        return id;
    }

    protected MockHttpServletRequestBuilder getJson(String url, Object... vars) {
        return get(url, vars).accept(MediaType.APPLICATION_JSON);
    }

    protected MockHttpServletRequestBuilder postJson(String url, Object body, Object... vars) {
        return withBody(post(url, vars), body);
    }

    protected MockHttpServletRequestBuilder putJson(String url, Object body, Object... vars) {
        return withBody(put(url, vars), body);
    }

    protected MockHttpServletRequestBuilder patchJson(String url, Object body, Object... vars) {
        return withBody(patch(url, vars), body);
    }

    private MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder b, Object body) {
        return b.contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).content(toJson(body));
    }

    /** Runs the request as the signed-in user (with a CSRF token). */
    protected ResultActions call(MockHttpServletRequestBuilder request) throws Exception {
        if (current == null) {
            throw new IllegalStateException("Call signInAs(role) first");
        }
        return mvc.perform(request.with(user(current)).with(csrf()));
    }

    protected JsonNode body(ResultActions result) throws Exception {
        return body(result.andReturn());
    }

    protected JsonNode body(MvcResult result) throws Exception {
        String text = result.getResponse().getContentAsString();
        return text.isEmpty() ? json.nullNode() : json.readTree(text);
    }

    protected String toJson(Object body) {
        if (body == null) {
            return "";
        }
        if (body instanceof String s) {
            return s;
        }
        try {
            return json.writeValueAsString(body);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
