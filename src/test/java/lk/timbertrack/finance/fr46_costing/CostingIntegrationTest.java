
package lk.timbertrack.finance.fr46_costing;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;

import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class CostingIntegrationTest extends ApiTestBase {

    private static final String RATES =
            "/api/v1/finance/costing/rates";

    private static final String ENTRIES =
            "/api/v1/finance/costing/entries";

    private static final String COSTING =
            "/api/v1/finance/costing";

    @Test
    void shouldGetCostRates() throws Exception {
        signInAs("ACCOUNTANT");

        call(getJson(RATES))
                .andExpect(status().isOk());
    }

    @Test
    void shouldGetCostEntries() throws Exception {
        signInAs("ACCOUNTANT");

        call(getJson(ENTRIES))
                .andExpect(status().isOk());
    }

    @Test
    void shouldGetCostingSummary() throws Exception {
        signInAs("ACCOUNTANT");

        call(getJson(COSTING))
                .andExpect(status().isOk());
    }

    @Test
    void shouldCreateCostRate() throws Exception {
        signInAs("ACCOUNTANT");

        String rateType = "TEST-" + UUID.randomUUID();

        Map<String, Object> request = Map.of(
                "rateType", rateType,
                "value", new BigDecimal("1250.0000"),
                "effectiveFrom", LocalDate.now()
        );

        call(postJson(RATES, request)
                .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rateType").value(rateType))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void shouldUpdatePendingCostRate() throws Exception {
        signInAs("ACCOUNTANT");

        String rateType = "UPDATE-" + UUID.randomUUID();

        Map<String, Object> createRequest = Map.of(
                "rateType", rateType,
                "value", new BigDecimal("1250.0000"),
                "effectiveFrom", LocalDate.now()
        );

        ResultActions createResult = call(postJson(RATES, createRequest)
                .header("Idempotency-Key", UUID.randomUUID().toString()));

        createResult.andExpect(status().isCreated());

        JsonNode created = json.readTree(
                createResult.andReturn().getResponse().getContentAsString()
        );

        Long id = created.get("id").asLong();
        Long version = created.get("version").asLong();

        Map<String, Object> updateRequest = Map.of(
                "value", new BigDecimal("1500.0000"),
                "version", version
        );

        call(putJson(RATES + "/" + id, updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.value").value(1500.0000))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void shouldRejectDuplicateCostRate() throws Exception {
        signInAs("ACCOUNTANT");

        String rateType = "DUPLICATE-" + UUID.randomUUID();

        LocalDate effectiveFrom = LocalDate.now();

        Map<String, Object> request = Map.of(
                "rateType", rateType,
                "value", new BigDecimal("1250.0000"),
                "effectiveFrom", effectiveFrom
        );

        call(postJson(RATES, request)
                .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isCreated());

        call(postJson(RATES, request)
                .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isConflict());
    }

@Test
void shouldNotUpdateApprovedCostRate() throws Exception {
    signInAs("ACCOUNTANT");

    String rateType = "APPROVED-" + UUID.randomUUID();

    Map<String, Object> createRequest = Map.of(
            "rateType", rateType,
            "value", new BigDecimal("1250.0000"),
            "effectiveFrom", LocalDate.now()
    );

    ResultActions createResult = call(postJson(RATES, createRequest)
            .header("Idempotency-Key", UUID.randomUUID().toString()));

    createResult.andExpect(status().isCreated());

    JsonNode created = json.readTree(
            createResult.andReturn().getResponse().getContentAsString()
    );

    Long id = created.get("id").asLong();
    Long version = created.get("version").asLong();

    // Another user approves the cost rate.
    signInAs("OWNER");

    ResultActions approveResult = call(postJson(
            RATES + "/" + id + "/approve",
            Map.of("version", version)
    ));

    approveResult.andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));

    JsonNode approved = json.readTree(
            approveResult.andReturn().getResponse().getContentAsString()
    );

    // Try updating with the latest version.
    signInAs("ACCOUNTANT");

    Map<String, Object> updateRequest = Map.of(
            "value", new BigDecimal("1500.0000"),
            "version", approved.get("version").asLong()
    );

    call(putJson(RATES + "/" + id, updateRequest))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
}

@Test
void shouldRequireReasonWhenRejectingCostRate() throws Exception {
    signInAs("ACCOUNTANT");

    String rateType = "REJECT-NOREASON-" + UUID.randomUUID();

    Map<String, Object> request = Map.of(
            "rateType", rateType,
            "value", new BigDecimal("1250.0000"),
            "effectiveFrom", LocalDate.now()
    );

    ResultActions createResult = call(postJson(RATES, request)
            .header("Idempotency-Key", UUID.randomUUID().toString()));

    createResult.andExpect(status().isCreated());

    JsonNode created = json.readTree(
            createResult.andReturn().getResponse().getContentAsString()
    );

    Long id = created.get("id").asLong();
    Long version = created.get("version").asLong();

    call(postJson(RATES + "/" + id + "/reject",
            Map.of("version", version)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
}

@Test
void shouldRejectPendingCostRateWithReason() throws Exception {
    signInAs("ACCOUNTANT");

    String rateType = "REJECT-" + UUID.randomUUID();

    Map<String, Object> request = Map.of(
            "rateType", rateType,
            "value", new BigDecimal("1250.0000"),
            "effectiveFrom", LocalDate.now()
    );

    ResultActions createResult = call(postJson(RATES, request)
            .header("Idempotency-Key", UUID.randomUUID().toString()));

    createResult.andExpect(status().isCreated());

    JsonNode created = json.readTree(
            createResult.andReturn().getResponse().getContentAsString()
    );

    Long id = created.get("id").asLong();
    Long version = created.get("version").asLong();

    call(postJson(RATES + "/" + id + "/reject",
            Map.of(
                    "version", version,
                    "reason", "Incorrect cost rate"
            )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));
}


}
