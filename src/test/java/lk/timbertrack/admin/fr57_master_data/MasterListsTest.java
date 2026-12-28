package lk.timbertrack.admin.fr57_master_data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class MasterListsTest extends ApiTestBase {

    private static final String BASE = "/api/v1/master-data";
    private static final String UNITS = BASE + "/units";
    private static final String SIZES = BASE + "/product-sizes";
    private static final String REASONS = BASE + "/reason-codes";
    private static final String IMPORT = BASE + "/species-import";
    private static final String TARGETS = "/api/v1/finance/profitability/margin-targets";

    private final String tag = UUID.randomUUID().toString().substring(0, 5).toUpperCase();

    @Test
    void unitsAreKeptByAnAdministratorAndAUnitInUseStaysActive() throws Exception {
        signInAs("ADMIN");
        JsonNode unit = body(call(postJson(UNITS, unit("U" + tag, "COUNT", null))).andExpect(status().isCreated()));
        call(postJson(UNITS, unit("u" + tag.toLowerCase(), "COUNT", null))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CODE"));
        call(postJson(UNITS, unit("V" + tag, "VOLUME", null))).andExpect(status().isBadRequest());

        JsonNode metre = find(body(call(getJson(UNITS))), "code", "M3");
        Map<String, Object> changed = unit("M3", "VOLUME", "2");
        call(putJson(UNITS + "/{id}", changed, metre.get("id").asLong())).andExpect(status().isBadRequest());

        JsonNode size = body(call(postJson(SIZES, size("S-" + tag, "U" + tag, "BY_PRODUCT", null, null, null)))
                .andExpect(status().isCreated()));
        Map<String, Object> off = unit("U" + tag, "COUNT", null);
        off.put("active", false);
        call(putJson(UNITS + "/{id}", off, unit.get("id").asLong())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UNIT_IN_USE"));

        Map<String, Object> retired = size("S-" + tag, "U" + tag, "BY_PRODUCT", null, null, null);
        retired.put("active", false);
        call(putJson(SIZES + "/{id}", retired, size.get("id").asLong())).andExpect(status().isOk());
        call(putJson(UNITS + "/{id}", off, unit.get("id").asLong())).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        signInAs("SAWMILL_SUPERVISOR");
        call(getJson(UNITS)).andExpect(status().isOk());
        call(postJson(UNITS, unit("W" + tag, "COUNT", null))).andExpect(status().isForbidden());
    }

    @Test
    void aStandardSizeShowsTheVolumeOfOnePiece() throws Exception {
        signInAs("ADMIN");
        JsonNode size = body(call(postJson(SIZES, size("P-" + tag, "M3", "SAWN", 25, 150, 3000))).andExpect(status().isCreated()));
        assertThat(size.get("volumeM3").decimalValue()).isEqualByComparingTo("0.0113");
        assertThat(size.get("unitSymbol").asText()).isEqualTo("m³");
        call(postJson(SIZES, size("Q-" + tag, "M3", "SAWN", 25, null, 3000))).andExpect(status().isBadRequest());
        call(postJson(SIZES, size("P-" + tag, "M3", "SAWN", 25, 150, 3000))).andExpect(status().isConflict());
        assertThat(find(body(call(getJson(SIZES))), "code", "PL-25100-30").get("volumeM3").decimalValue())
                .isEqualByComparingTo("0.0075");
    }

    @Test
    void reasonCodesCountTheirUseOnlyWhereRecordsKeepACode() throws Exception {
        signInAs("ADMIN");
        JsonNode reason = body(call(postJson(REASONS, reason("STOCK_ADJUSTMENT", "ADJ-" + tag))).andExpect(status().isCreated()));
        assertThat(reason.get("usedThisYear").asInt()).isZero();
        JsonNode tree = body(call(postJson(REASONS, reason("TREE_REJECTION", "TR-" + tag))).andExpect(status().isCreated()));
        assertThat(tree.has("usedThisYear")).isFalse();
        call(postJson(REASONS, reason("RETURN", "adj-" + tag.toLowerCase()))).andExpect(status().isConflict());

        Map<String, Object> moved = reason("RETURN", "ADJ-" + tag);
        call(putJson(REASONS + "/{id}", moved, reason.get("id").asLong())).andExpect(status().isBadRequest());
    }

    @Test
    void anImportReportsEveryRowAndLeavesExistingSpeciesAlone() throws Exception {
        signInAs("ADMIN");
        String code = "I" + tag;
        List<Map<String, Object>> rows = List.of(row(2, code, "Imported " + tag, "No"), row(3, "", "No code " + tag, "No"),
                row(4, "J" + tag, "Unsure " + tag, "Maybe"), row(5, code, "Twice " + tag, "No"));

        JsonNode check = body(call(postJson(IMPORT, Map.of("rows", rows, "dryRun", true))).andExpect(status().isOk()));
        assertThat(check.get("ready").asInt()).isEqualTo(1);
        assertThat(check.get("errors").asInt()).isEqualTo(2);
        assertThat(check.get("duplicates").asInt()).isEqualTo(1);
        assertThat(check.get("imported").asInt()).isZero();
        assertThat(speciesWithCode(code)).isZero();

        call(postJson(IMPORT, Map.of("rows", rows, "dryRun", false))).andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1));
        assertThat(speciesWithCode(code)).isEqualTo(1);
        call(postJson(IMPORT, Map.of("rows", rows, "dryRun", false))).andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0));
    }

    @Test
    void aWaitingTaxRateIsListedForApprovalAndTheHistoryNamesWhoChangedWhat() throws Exception {
        signInAs("ADMIN");
        String code = "T" + tag;
        long id = body(call(postJson(BASE + "/tax-rates", Map.of("code", code, "name", "Test levy " + tag, "taxType", "LEVY",
                "ratePct", 2, "appliesTo", "LOCAL_SALES", "effectiveFrom", LocalDate.now().plusYears(3).toString())))
                .andExpect(status().isCreated())).get("id").asLong();
        JsonNode waiting = find(body(call(getJson(BASE + "/changes/pending"))), "record", code);
        assertThat(waiting.get("kind").asText()).isEqualTo("TAX_RATE");
        assertThat(waiting.get("mine").asBoolean()).isTrue();
        assertThat(waiting.get("differences").get(0).get("to").asText()).isEqualTo("2%");

        signInAs("ADMIN");
        assertThat(find(body(call(getJson(BASE + "/changes/pending"))), "record", code).get("mine").asBoolean()).isFalse();
        call(postJson(BASE + "/tax-rates/{id}/reject", Map.of("reason", "Test clean-up"), id)).andExpect(status().isOk());

        JsonNode history = body(call(getJson(BASE + "/changes/history")).andExpect(status().isOk()));
        assertThat(history).anySatisfy(entry -> {
            assertThat(entry.get("list").asText()).isEqualTo("admin.tax_rates");
            assertThat(entry.get("record").asText()).isEqualTo(code);
            assertThat(entry.has("by")).isTrue();
        });
        // A decision stores only the new status; the entry still names the rate, not its database id.
        assertThat(history).anySatisfy(entry -> {
            assertThat(entry.get("action").asText()).isEqualTo("REJECT");
            assertThat(entry.get("record").asText()).isEqualTo(code);
        });

        signInAs("SAWMILL_SUPERVISOR");
        call(getJson(BASE + "/changes/history")).andExpect(status().isForbidden());
    }

    @Test
    void marginTargetsPerSpeciesReachTheProfitabilityScreen() throws Exception {
        signInAs("ADMIN");
        JsonNode targets = body(call(getJson(TARGETS)).andExpect(status().isOk()));
        JsonNode first = targets.get("speciesTargets").get(0);
        long species = first.get("speciesId").asLong();
        String name = first.get("species").asText();

        call(putJson(TARGETS, targets(20, 30, species, 35))).andExpect(status().isBadRequest());
        call(putJson(TARGETS, targets(28, 15, species, 10))).andExpect(status().isBadRequest());
        call(putJson(TARGETS, targets(28, 15, species, 31))).andExpect(status().isOk())
                .andExpect(jsonPath("$.targetPct").value(28)).andExpect(jsonPath("$.warnWithinPts").value(3));

        JsonNode settings = body(call(getJson("/api/v1/finance/profitability")).andExpect(status().isOk())).get("settings");
        assertThat(settings.get("speciesTargets").get(name).decimalValue()).isEqualByComparingTo("31");
        assertThat(settings.get("floorPct").decimalValue()).isEqualByComparingTo("15");

        // Other profitability tests use the default targets.
        jdbc.update("DELETE FROM finance.margin_settings WHERE effective_from = current_date AND species_targets IS NOT NULL");
    }

    private Map<String, Object> unit(String code, String type, String factor) {
        Map<String, Object> unit = new LinkedHashMap<>();
        unit.put("code", code);
        unit.put("name", "Unit " + code);
        unit.put("symbol", code.toLowerCase());
        unit.put("unitType", type);
        unit.put("factor", factor);
        return unit;
    }

    private Map<String, Object> size(String code, String unit, String category, Integer t, Integer w, Integer l) {
        Map<String, Object> size = new LinkedHashMap<>();
        size.put("code", code);
        size.put("product", "Plank");
        size.put("category", category);
        size.put("thicknessMm", t);
        size.put("widthMm", w);
        size.put("lengthMm", l);
        size.put("unitCode", unit);
        return size;
    }

    private Map<String, Object> reason(String list, String code) {
        return new LinkedHashMap<>(Map.of("list", list, "code", code, "reason", "Reason " + code, "needsApproval", true,
                "needsPhoto", false));
    }

    private Map<String, Object> row(int row, String code, String name, String protectedText) {
        return Map.of("row", row, "code", code, "nameEn", name, "protectedText", protectedText);
    }

    private Map<String, Object> targets(int target, int minimum, long species, int speciesTarget) {
        return Map.of("targetPct", target, "minimumPct", minimum, "warnWithinPts", 3,
                "speciesTargets", List.of(Map.of("speciesId", species, "targetPct", speciesTarget)));
    }

    private int speciesWithCode(String code) {
        return jdbc.queryForObject("SELECT count(*) FROM admin.species WHERE code = ?", Integer.class, code);
    }

    private static JsonNode find(JsonNode list, String field, String value) {
        for (JsonNode node : list) {
            if (value.equals(node.path(field).asText())) {
                return node;
            }
        }
        throw new AssertionError(value + " is not in the list");
    }
}
