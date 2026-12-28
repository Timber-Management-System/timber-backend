package lk.timbertrack.admin.fr57_master_data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.admin.fr57_master_data.service.TaxRateService;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class LocationAndTaxRateTest extends ApiTestBase {

    private static final String LOCATIONS = "/api/v1/inventory/stock-by-location/locations";
    private static final String RATES = "/api/v1/master-data/tax-rates";

    @Autowired
    private TaxRateService taxRates;

    private final String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

    @Test
    void locationsKeepCapacityAndRefuseDuplicatesLoopsAndStockedDeactivation() throws Exception {
        signInAs("ADMIN");
        JsonNode store = add(Map.of("code", "ST-" + tag, "name", "Store", "type", "WAREHOUSE", "capacityM3", 400));
        JsonNode rack = add(Map.of("code", "R-" + tag, "name", "Rack", "type", "RACK", "parentId", store.get("id").asLong(),
                "capacityM3", 60));
        assertThat(rack.get("capacityM3").decimalValue()).isEqualByComparingTo("60");

        call(postJson(LOCATIONS, Map.of("code", "st-" + tag.toLowerCase(), "name", "Again"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_LOCATION_CODE"));
        call(putJson(LOCATIONS + "/{id}", Map.of("parentId", rack.get("id").asLong(), "version", store.get("version").asLong()),
                store.get("id").asText())).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_PARENT"));
        // The store holds an active rack, and the rack holds stock.
        deactivate(store).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOCATION_IN_USE"));
        jdbc.update("INSERT INTO inventory.stock_items (item_code, location_id, on_hand_m3) VALUES (?, ?, 1.5)", "LOC-" + tag,
                rack.get("id").asLong());
        deactivate(rack).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOCATION_IN_USE"));
        jdbc.update("UPDATE inventory.stock_items SET on_hand_m3 = 0 WHERE item_code = ?", "LOC-" + tag);
        deactivate(rack).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

        JsonNode cleared = body(call(putJson(LOCATIONS + "/{id}", Map.of("capacityM3", 0, "version", store.get("version").asLong()),
                store.get("id").asText())).andExpect(status().isOk()));
        assertThat(cleared.has("capacityM3")).isFalse();
    }

    @Test
    void aTaxRateNeedsASecondPersonAndEndsTheOneItReplaces() throws Exception {
        LocalDate today = CompanyClock.today();
        signInAs("ADMIN");
        // A levy on export sales, so no other test's invoices change.
        JsonNode first = propose("A" + tag, "LEVY", "EXPORT_SALES", "1.00", today.minusDays(30));
        assertThat(first.get("status").asText()).isEqualTo("PENDING");
        assertThat(first.get("mine").asBoolean()).isTrue();
        call(postJson(RATES + "/{id}/approve", Map.of(), first.get("id").asText())).andExpect(status().isForbidden());

        signInAs("ADMIN");
        approve(first).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        approve(first).andExpect(status().isConflict());

        call(postJson(RATES, rate("B" + tag, "LEVY", "EXPORT_SALES", "2.00", today.minusDays(30)))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TAX_RATE_DATE"));
        call(postJson(RATES, rate("A" + tag, "LEVY", "EXPORT_SALES", "2.00", today.plusDays(10)))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CODE"));
        JsonNode next = propose("B" + tag, "LEVY", "EXPORT_SALES", "2.00", today.plusDays(10));
        signInAs("ADMIN");
        approve(next).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SCHEDULED"));
        JsonNode all = body(call(getJson(RATES)).andExpect(status().isOk()));
        for (JsonNode r : all) {
            if (r.get("code").asText().equals("A" + tag)) {
                assertThat(r.get("effectiveTo").asText()).isEqualTo(today.plusDays(9).toString());
                assertThat(r.get("status").asText()).isEqualTo("ACTIVE");
            }
        }

        JsonNode rejected = propose("C" + tag, "OTHER", "EXPORT_SALES", "3.00", today);
        call(postJson(RATES + "/{id}/reject", Map.of("reason", "Wrong rate entered"), rejected.get("id").asText()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));

        signInAs("MANAGEMENT");
        call(getJson(RATES)).andExpect(status().isOk());
        call(postJson(RATES, rate("D" + tag, "OTHER", "EXPORT_SALES", "1.00", today))).andExpect(status().isForbidden());
    }

    @Test
    void invoicesUseTheVatRateInForceThatDay() throws Exception {
        LocalDate today = CompanyClock.today();
        assertThat(taxRates.vatRateOn(today)).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("18"));
        signInAs("ADMIN");
        LocalDate later = today.plusYears(5);
        JsonNode vat = propose("V" + tag, "VAT", "LOCAL_SALES", "20.00", later);
        assertThat(taxRates.vatRateOn(later)).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("18"));
        signInAs("ADMIN");
        approve(vat).andExpect(status().isOk());
        assertThat(taxRates.vatRateOn(later)).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo(new BigDecimal("20")));
        assertThat(taxRates.vatRateOn(today)).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("18"));
    }

    private JsonNode add(Map<String, Object> location) throws Exception {
        return body(call(postJson(LOCATIONS, location)).andExpect(status().isCreated()));
    }

    private org.springframework.test.web.servlet.ResultActions deactivate(JsonNode location) throws Exception {
        return call(putJson(LOCATIONS + "/{id}", Map.of("active", false, "version", location.get("version").asLong()),
                location.get("id").asText()));
    }

    private static Map<String, Object> rate(String code, String type, String appliesTo, String pct, LocalDate from) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("name", "Test " + code);
        m.put("taxType", type);
        m.put("ratePct", new BigDecimal(pct));
        m.put("appliesTo", appliesTo);
        m.put("effectiveFrom", from.toString());
        return m;
    }

    private JsonNode propose(String code, String type, String appliesTo, String pct, LocalDate from) throws Exception {
        return body(call(postJson(RATES, rate(code, type, appliesTo, pct, from))).andExpect(status().isCreated()));
    }

    private org.springframework.test.web.servlet.ResultActions approve(JsonNode rate) throws Exception {
        return call(postJson(RATES + "/{id}/approve", Map.of(), rate.get("id").asText()));
    }
}
