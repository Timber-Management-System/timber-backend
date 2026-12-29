package lk.timbertrack.reporting.wr02_dashboard;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** WR-02: every role gets its figures; a role never gets figures of an area it cannot read. */
class DashboardIntegrationTest extends ApiTestBase {

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "MANAGEMENT", "OWNER", "COMPLIANCE", "YARD_MANAGER", "TRANSPORT", "SALES", "ACCOUNTANT",
            "FORESTRY_SUPERVISOR", "SAWMILL_MANAGER", "PURCHASING", "AUDITOR", "FIELD_TEAM"})
    void everyRoleGetsADashboard(String role) throws Exception {
        signInAs(role);
        call(getJson("/api/v1/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis").isNotEmpty())
                .andExpect(jsonPath("$.widgets").isNotEmpty());
    }

    @Test
    void figuresFollowThePermissions() throws Exception {
        signInAs("TRANSPORT");
        call(getJson("/api/v1/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis[*].label").value(hasItem("In transit")))
                .andExpect(jsonPath("$.kpis[*].label").value(not(hasItem("Receivables"))));
    }
}
