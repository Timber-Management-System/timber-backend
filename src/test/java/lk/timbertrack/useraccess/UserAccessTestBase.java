package lk.timbertrack.useraccess;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Shared set-up for the FR-01 and FR-02 tests: the whole app on an embedded PostgreSQL, a mock mail sender
 * (so tests can read the e-mailed codes) and helpers to create users and sign in with a real session cookie.
 * Each test gets its own client IP so the sign-in rate limit (10 a minute per IP) never mixes tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
public abstract class UserAccessTestBase {

    protected static final String PASSWORD = "Timber@2026";
    private static final Pattern CODE = Pattern.compile("Your code: (\\d{6})");

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected AppUserDetailsService userDetails;
    @MockitoBean
    protected JavaMailSender mailSender;

    private String ip = randomIp();

    private static String randomIp() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return "10." + r.nextInt(1, 250) + "." + r.nextInt(1, 250) + "." + r.nextInt(1, 250);
    }

    /** Continues the test from another client IP (a fresh sign-in rate-limit budget). */
    protected void newClientIp() {
        ip = randomIp();
    }

    /** A unique e-mail for this test. */
    protected static String email(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
    }

    /** Inserts an ACTIVE user with {@link #PASSWORD} and the given role code; returns the id. */
    protected long createUser(String email, String roleCode, String employeeId) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, employee_id, password_changed)
                VALUES (?, 'Test user', ?, 'ACTIVE', ?, now()) RETURNING id
                """, Long.class, email, passwordEncoder.encode(PASSWORD), employeeId);
        if (roleCode != null) {
            jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ?", id, roleCode);
        }
        return id;
    }

    protected AppUserDetails details(String email) {
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    /** This test's client IP and a CSRF token. */
    protected RequestPostProcessor client() {
        return request -> {
            request.setRemoteAddr(ip);
            return csrf().postProcessRequest(request);
        };
    }

    protected MockHttpServletRequestBuilder jsonPost(String url, String body, Cookie... cookies) {
        MockHttpServletRequestBuilder b = post(url).with(client()).contentType(MediaType.APPLICATION_JSON).content(body);
        return cookies.length == 0 ? b : b.cookie(cookies);
    }

    protected ResultActions login(String identifier, String password, boolean remember, Cookie... cookies) throws Exception {
        return mvc.perform(jsonPost("/api/v1/auth/login",
                "{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\",\"remember\":" + remember + "}", cookies));
    }

    protected static Cookie session(MvcResult result) {
        return result.getResponse().getCookie("tms_session");
    }

    protected JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    /** Waits for the next account e-mail to the address and returns the 6-digit code in it. */
    protected String mailedCode(String to) {
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(5000).atLeastOnce()).send(sent.capture());
        for (int i = sent.getAllValues().size() - 1; i >= 0; i--) {
            SimpleMailMessage m = sent.getAllValues().get(i);
            if (m.getTo() != null && m.getTo()[0].equalsIgnoreCase(to)) {
                Matcher matcher = CODE.matcher(m.getText());
                if (matcher.find()) {
                    return matcher.group(1);
                }
            }
        }
        throw new AssertionError("No account e-mail was sent to " + to);
    }

    protected void resetMail() {
        Mockito.reset(mailSender);
        Mockito.doNothing().when(mailSender).send(any(SimpleMailMessage.class));
    }
}
