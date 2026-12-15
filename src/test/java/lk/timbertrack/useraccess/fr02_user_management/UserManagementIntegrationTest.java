package lk.timbertrack.useraccess.fr02_user_management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.useraccess.UserAccessTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** FR-02 users (create, edit, lock, deactivate, reset, last admin) and FR-01.14 / FR-01.25 roles and permissions. */
class UserManagementIntegrationTest extends UserAccessTestBase {

    AppUserDetails admin;
    long adminId;

    @BeforeEach
    void signedInAdmin() {
        String email = email("admin");
        adminId = createUser(email, "ADMIN", null);
        admin = details(email);
    }

    @Test
    void createUserWithRoleRejectsDuplicatesAndFilters() throws Exception {
        String email = email("new");
        String employeeId = "E" + email.substring(4, 10).toUpperCase();
        JsonNode created = read(send(post("/api/v1/users"), """
                {"fullName":"Nimal Perera","email":"%s","employeeId":"%s","mobile":"0771234567","role":"ACCOUNTANT",
                 "siteTeam":"Kegalle yard","language":"si","active":true,"requireMfa":true,"password":"Start@2026","forcePasswordChange":true}
                """.formatted(email, employeeId))
                .andExpect(status().isCreated()).andReturn());
        assertThat(created.get("role").asText()).isEqualTo("ACCOUNTANT");
        assertThat(created.get("mobile").asText()).isEqualTo("0771234567");
        assertThat(created.get("language").asText()).isEqualTo("si");
        assertThat(created.get("mfaRequired").asBoolean()).isTrue();
        assertThat(created.get("mustChangePassword").asBoolean()).isTrue();
        assertThat(created.has("passwordHash")).isFalse();

        send(post("/api/v1/users"), "{\"fullName\":\"Copy\",\"email\":\"%s\"}".formatted(email.toUpperCase()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        send(post("/api/v1/users"), "{\"fullName\":\"Copy\",\"email\":\"%s\",\"employeeId\":\"%s\"}".formatted(email("other"), employeeId.toLowerCase()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMPLOYEE_ID_TAKEN"));
        send(post("/api/v1/users"), "{\"fullName\":\"Weak\",\"email\":\"%s\",\"password\":\"password\"}".formatted(email("weak")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));

        mvc.perform(get("/api/v1/users").param("role", "ACCOUNTANT").param("search", employeeId).with(user(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].email").value(email));
        mvc.perform(get("/api/v1/users").param("role", "SALES_OFFICER").param("q", employeeId).with(user(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void inviteSendsACodeThatSetsTheFirstPassword() throws Exception {
        String email = email("invite");
        send(post("/api/v1/users"), "{\"fullName\":\"Invited\",\"email\":\"%s\",\"role\":\"ACCOUNTANT\",\"sendInvite\":true}".formatted(email))
                .andExpect(status().isCreated());
        login(email, PASSWORD, false).andExpect(status().isUnauthorized());
        String code = mailedCode(email);
        mvc.perform(jsonPost("/api/v1/auth/password/reset",
                        "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"First@2026\"}".formatted(email, code)))
                .andExpect(status().isNoContent());
        login(email, "First@2026", false).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ACCOUNTANT"));
    }

    @Test
    void lockUnlockDeactivateReactivateAndOwnAccount() throws Exception {
        String email = email("worker");
        long id = createUser(email, "ACCOUNTANT", null);

        send(post("/api/v1/users/" + adminId + "/lock"), "{\"version\":0}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OWN_ACCOUNT"));
        send(post("/api/v1/users/" + id + "/lock"), "{\"version\":0}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LOCKED"));
        login(email, PASSWORD, false).andExpect(status().is(423));
        send(post("/api/v1/users/" + id + "/unlock"), "{\"version\":1}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        send(post("/api/v1/users/" + id + "/deactivate"), "{\"version\":2}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        send(post("/api/v1/users/" + id + "/deactivate"), "{\"version\":2,\"reason\":\"Left the company\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DEACTIVATED"));
        login(email, PASSWORD, false).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_DEACTIVATED"));
        send(post("/api/v1/users/" + id + "/reactivate"), "{\"version\":3}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        login(email, PASSWORD, false).andExpect(status().isOk());

        mvc.perform(get("/api/v1/users/" + id + "/open-items").with(user(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void lastActiveAdministratorIsProtected() throws Exception {
        String otherEmail = email("admin2");
        long other = createUser(otherEmail, "ADMIN", null);
        List<Long> parked = jdbc.queryForList("""
                SELECT DISTINCT u.id FROM auth.users u JOIN auth.user_roles ur ON ur.user_id = u.id
                  JOIN auth.roles r ON r.id = ur.role_id AND r.code = 'ADMIN'
                 WHERE u.status = 'ACTIVE' AND u.id NOT IN (?, ?)
                """, Long.class, adminId, other);
        jdbc.update("UPDATE auth.users SET status = 'LOCKED' WHERE id = ANY (?)", (Object) parked.toArray(new Long[0]));
        try {
            AppUserDetails otherAdmin = details(otherEmail);
            Long accountant = jdbc.queryForObject("SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT'", Long.class);
            send(post("/api/v1/users/" + other + "/deactivate"), "{\"version\":0,\"reason\":\"test\"}").andExpect(status().isOk());
            mvc.perform(put("/api/v1/users/" + adminId + "/roles").with(user(otherAdmin)).with(client())
                            .contentType(MediaType.APPLICATION_JSON).content("[" + accountant + "]"))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_ADMIN"));
            mvc.perform(post("/api/v1/users/" + adminId + "/deactivate").with(user(otherAdmin)).with(client())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"reason\":\"test\"}"))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_ADMIN"));
        } finally {
            jdbc.update("UPDATE auth.users SET status = 'ACTIVE' WHERE id = ANY (?)", (Object) parked.toArray(new Long[0]));
        }
    }

    @Test
    void adminPasswordResetWithTemporaryPasswordOrLink() throws Exception {
        String email = email("forgetful");
        long id = createUser(email, "ACCOUNTANT", null);
        jdbc.update("UPDATE auth.users SET status = 'LOCKED' WHERE id = ?", id);

        send(post("/api/v1/users/" + id + "/reset-password"), "{\"method\":\"temporary\",\"temporaryPassword\":\"Temp@2026x\",\"unlock\":true}")
                .andExpect(status().isNoContent());
        login(email, "Temp@2026x", false).andExpect(status().isOk()).andExpect(jsonPath("$.mustChangePassword").value(true));

        send(post("/api/v1/users/" + id + "/reset-password"), "{\"method\":\"link\"}").andExpect(status().isNoContent());
        String code = mailedCode(email);
        mvc.perform(jsonPost("/api/v1/auth/password/reset", "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"Mine@2026x\"}".formatted(email, code)))
                .andExpect(status().isNoContent());
        login(email, "Mine@2026x", false).andExpect(status().isOk()).andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    void customRoleCopiesPermissionsAndBuiltInRolesAreProtected() throws Exception {
        String name = "Yard checker " + email("r").substring(2, 8);
        JsonNode role = read(send(post("/api/v1/roles"), "{\"name\":\"%s\",\"copyFrom\":\"ACCOUNTANT\",\"mfaRequired\":true}".formatted(name))
                .andExpect(status().isCreated()).andReturn());
        long roleId = role.get("id").asLong();
        assertThat(role.get("code").asText()).isEqualTo(name.toUpperCase().replace(' ', '_'));
        assertThat(role.get("isSystem").asBoolean()).isFalse();
        assertThat(role.get("userCount").asLong()).isZero();

        Integer copied = jdbc.queryForObject("SELECT count(*) FROM auth.role_permissions WHERE role_id = ?", Integer.class, roleId);
        Integer source = jdbc.queryForObject("""
                SELECT count(*) FROM auth.role_permissions WHERE role_id = (SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT')
                """, Integer.class);
        assertThat(copied).isEqualTo(source);

        send(post("/api/v1/roles"), "{\"name\":\"%s\"}".formatted(name)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ROLE_EXISTS"));

        send(put("/api/v1/roles/" + roleId + "/permissions"), "[{\"area\":\"inventory\",\"canRead\":true,\"canUpdate\":true}]")
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/roles/" + roleId + "/permissions").with(user(admin)))
                .andExpect(jsonPath("$[?(@.area == 'INVENTORY')].canUpdate").value(true));
        send(put("/api/v1/roles/" + roleId + "/permissions"), "[{\"area\":\"NOT_AN_AREA\",\"canRead\":true}]")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        Long adminRole = jdbc.queryForObject("SELECT id FROM auth.roles WHERE code = 'ADMIN'", Long.class);
        Long adminVersion = jdbc.queryForObject("SELECT version FROM auth.roles WHERE code = 'ADMIN'", Long.class);
        send(put("/api/v1/roles/" + adminRole + "/permissions"), "[{\"area\":\"REPORTS\",\"canRead\":false}]")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        send(put("/api/v1/roles/" + adminRole), "{\"active\":false,\"version\":%d}".formatted(adminVersion))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        send(put("/api/v1/roles/" + adminRole), "{\"code\":\"BOSS\",\"version\":%d}".formatted(adminVersion))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        Integer audits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE action = 'SET_PERMISSIONS' AND entity_id = ?", Integer.class, roleId);
        assertThat(audits).isEqualTo(1);
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(user(admin)).with(client()).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
