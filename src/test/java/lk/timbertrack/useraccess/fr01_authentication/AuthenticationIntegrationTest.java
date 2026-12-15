package lk.timbertrack.useraccess.fr01_authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import lk.timbertrack.useraccess.UserAccessTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** FR-01 sign-in, lockout, MFA, trusted devices, forgot / reset password and the forced password change. */
class AuthenticationIntegrationTest extends UserAccessTestBase {

    @Test
    void signInWithEmployeeIdAndRememberMe() throws Exception {
        String email = email("emp");
        String employeeId = "EMP-" + email.substring(4, 10);
        createUser(email, "ACCOUNTANT", employeeId);

        MvcResult result = login(employeeId.toLowerCase(), PASSWORD, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("DONE"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.employeeId").value(employeeId))
                .andExpect(jsonPath("$.role").value("ACCOUNTANT"))
                .andExpect(jsonPath("$.mfaEnabled").value(false))
                .andReturn();
        Cookie session = session(result);
        assertThat(session).isNotNull();
        // Remember me: a persistent cookie, and the server keeps the session for 30 days without activity (FR-01.6).
        assertThat(result.getResponse().getHeaders("Set-Cookie")).anySatisfy(h -> assertThat(h).startsWith("tms_session=").contains("Max-Age="));
        Integer idle = jdbc.queryForObject("SELECT max(max_inactive_interval) FROM auth.spring_session WHERE principal_name = ?", Integer.class, email);
        assertThat(idle).isEqualTo(30 * 24 * 3600);
        MvcResult plain = login(email, PASSWORD, false).andExpect(status().isOk()).andReturn();
        assertThat(plain.getResponse().getHeaders("Set-Cookie")).anySatisfy(h -> assertThat(h).startsWith("tms_session=").doesNotContain("Max-Age="));

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        Integer logins = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE action = 'LOGIN' AND entity_type = 'auth.users' "
                + "AND entity_id = (SELECT id FROM auth.users WHERE email = ?)", Integer.class, email);
        assertThat(logins).isEqualTo(2);
    }

    @Test
    void wrongPasswordLocksAfterFiveTriesAndDeactivatedUsersCannotSignIn() throws Exception {
        String email = email("lock");
        createUser(email, "ACCOUNTANT", null);
        login("nobody@test.local", PASSWORD, false).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        for (int i = 0; i < 5; i++) {
            login(email, "Wrong@2026", false).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
        login(email, PASSWORD, false).andExpect(status().is(423)).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

        String gone = email("gone");
        createUser(gone, "ACCOUNTANT", null);
        jdbc.update("UPDATE auth.users SET status = 'DEACTIVATED' WHERE email = ?", gone);
        login(gone, PASSWORD, false).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_DEACTIVATED"));
    }

    @Test
    void mfaEnrolmentSignInTrustedDeviceAndBackupCode() throws Exception {
        String email = email("mfa");
        createUser(email, "ADMIN", null);
        Cookie session = session(login(email, PASSWORD, false).andExpect(jsonPath("$.mfaSetupRequired").value(true)).andReturn());

        JsonNode enrol = read(mvc.perform(jsonPost("/api/v1/auth/mfa/enrol", "{}", session)).andExpect(status().isOk()).andReturn());
        String secret = enrol.get("secret").asText();
        assertThat(enrol.get("qrCode").asText()).startsWith("data:image/png;base64,");
        assertThat(enrol.get("otpauthUri").asText()).startsWith("otpauth://totp/");
        assertThat(enrol.get("backupCodes")).hasSize(10);
        String backup = enrol.get("backupCodes").get(0).asText();

        mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"000000\"}", session))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"" + totp(secret) + "\"}", session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mfaEnabled").value(true)).andExpect(jsonPath("$.mfaSetupRequired").value(false));

        // Password step: half signed in, the API still answers 401.
        Cookie pending = session(login(email, PASSWORD, false).andExpect(jsonPath("$.next").value("MFA"))
                .andExpect(jsonPath("$.email").doesNotExist()).andReturn());
        mvc.perform(get("/api/v1/auth/me").cookie(pending)).andExpect(status().isUnauthorized());
        mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"123456\"}", pending))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        MvcResult done = mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"" + totp(secret) + "\",\"trustDevice\":true}", pending))
                .andExpect(status().isOk()).andExpect(jsonPath("$.next").value("DONE")).andReturn();
        Cookie signedIn = session(done);
        Cookie trusted = done.getResponse().getCookie("tms_trusted_device");
        assertThat(trusted).isNotNull();
        assertThat(trusted.isHttpOnly()).isTrue();
        mvc.perform(get("/api/v1/auth/me").cookie(signedIn)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        // A trusted browser skips the code (FR-01.5).
        login(email, PASSWORD, false, trusted).andExpect(jsonPath("$.next").value("DONE"));

        // A backup code works once.
        newClientIp();
        Cookie pending2 = session(login(email, PASSWORD, false).andExpect(jsonPath("$.next").value("MFA")).andReturn());
        mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"" + backup.toLowerCase() + "\",\"backupCode\":true}", pending2))
                .andExpect(status().isOk()).andExpect(jsonPath("$.next").value("DONE"));
        Cookie pending3 = session(login(email, PASSWORD, false).andReturn());
        mvc.perform(jsonPost("/api/v1/auth/mfa/verify", "{\"code\":\"" + backup + "\",\"backupCode\":true}", pending3))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));

        byte[] stored = jdbc.queryForObject("SELECT secret_enc FROM auth.user_mfa WHERE user_id = (SELECT id FROM auth.users WHERE email = ?)",
                byte[].class, email);
        assertThat(new String(stored, java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain(secret);
    }

    @Test
    void forgotAndResetPasswordWithAnEmailedCode() throws Exception {
        String email = email("reset");
        createUser(email, "ACCOUNTANT", null);

        mvc.perform(jsonPost("/api/v1/auth/password/forgot", "{\"email\":\"unknown@test.local\"}")).andExpect(status().isAccepted());
        mvc.perform(jsonPost("/api/v1/auth/password/forgot", "{\"email\":\"" + email.toUpperCase() + "\"}")).andExpect(status().isAccepted());
        String code = mailedCode(email);
        String wrong = code.equals("000000") ? "111111" : "000000";

        mvc.perform(jsonPost("/api/v1/auth/password/reset", body(email, wrong, "New@Pass2026")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        mvc.perform(jsonPost("/api/v1/auth/password/reset", body(email, code, "weakpass")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));
        mvc.perform(jsonPost("/api/v1/auth/password/reset", body(email, code, PASSWORD)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));
        mvc.perform(jsonPost("/api/v1/auth/password/reset", body(email, code, "New@Pass2026"))).andExpect(status().isNoContent());
        mvc.perform(jsonPost("/api/v1/auth/password/reset", body(email, code, "Other@Pass2026")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));

        login(email, "New@Pass2026", false).andExpect(status().isOk()).andExpect(jsonPath("$.next").value("DONE"));
        String hash = jdbc.queryForObject("SELECT token_hash FROM auth.password_reset_tokens WHERE user_id = (SELECT id FROM auth.users WHERE email = ?) "
                + "ORDER BY id DESC LIMIT 1", String.class, email);
        assertThat(hash).hasSize(64).doesNotContain(code);
    }

    @Test
    void mustChangePasswordBlocksTheApiUntilChanged() throws Exception {
        String email = email("must");
        long id = createUser(email, "ADMIN", null);
        jdbc.update("UPDATE auth.users SET must_change_password = true WHERE id = ?", id);
        Cookie session = session(login(email, PASSWORD, false).andExpect(jsonPath("$.mustChangePassword").value(true)).andReturn());

        mvc.perform(get("/api/v1/users").cookie(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mvc.perform(jsonPost("/api/v1/auth/password/change", "{\"currentPassword\":\"Wrong@2026\",\"newPassword\":\"Changed@2026\"}", session))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));
        mvc.perform(jsonPost("/api/v1/auth/password/change", "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"Changed@2026\"}", session))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/users").cookie(session)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").with(user(details(email)))).andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    private static String body(String email, String code, String password) {
        return "{\"email\":\"" + email + "\",\"code\":\"" + code + "\",\"newPassword\":\"" + password + "\"}";
    }

    private static String totp(String secret) throws Exception {
        return new DefaultCodeGenerator().generate(secret, Math.floorDiv(Instant.now().getEpochSecond(), 30));
    }
}
