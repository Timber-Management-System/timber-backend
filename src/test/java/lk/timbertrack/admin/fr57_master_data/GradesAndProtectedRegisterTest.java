package lk.timbertrack.admin.fr57_master_data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedAttemptLog;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class GradesAndProtectedRegisterTest extends ApiTestBase {

    private static final String GRADES = "/api/v1/master-data/grades";
    private static final String RULES = "/api/v1/master-data/grade-rules";
    private static final String SPECIES = "/api/v1/master-data/species";
    private static final String REGISTER = "/api/v1/master-data/protected-species";
    private static final String LIST = "/api/v1/site-tree/protected-species";

    @Autowired
    private ProtectedAttemptLog attempts;

    private final String tag = UUID.randomUUID().toString().substring(0, 5).toUpperCase();

    @Test
    void gradesAreAddedEditedAndDeactivatedByAnAdministrator() throws Exception {
        signInAs("ADMIN");
        JsonNode grade = body(call(postJson(GRADES, grade("L" + tag, "Log class " + tag, "RAW_LOGS", null)))
                .andExpect(status().isCreated()));
        call(postJson(GRADES, grade("l" + tag.toLowerCase(), "Again", "RAW_LOGS", null))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CODE"));

        Map<String, Object> change = grade("L" + tag, "Renamed", "RAW_LOGS", grade.get("version").asLong());
        change.put("active", false);
        call(putJson(GRADES + "/{id}", change, grade.get("id").asText())).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed")).andExpect(jsonPath("$.active").value(false));
        // The version is now stale.
        call(putJson(GRADES + "/{id}", change, grade.get("id").asText())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        signInAs("SAWMILL_SUPERVISOR");
        call(getJson(GRADES)).andExpect(status().isOk());
        call(postJson(GRADES, grade("X" + tag, "No right", "RAW_LOGS", null))).andExpect(status().isForbidden());
    }

    @Test
    void newGradeLimitsApplyOnlyAfterASecondPersonApprovesThem() throws Exception {
        signInAs("ADMIN");
        JsonNode before = body(call(getJson(RULES)).andExpect(status().isOk())).get("current");
        List<Map<String, Object>> proposal = new ArrayList<>();
        for (JsonNode rule : before.get("rules")) {
            Map<String, Object> copy = new LinkedHashMap<>();
            rule.fields().forEachRemaining(f -> copy.put(f.getKey(), f.getValue().isTextual() ? f.getValue().asText() : f.getValue().numberValue()));
            if ("B".equals(copy.get("grade"))) {
                copy.put("priceFactor", 0.80);
            }
            proposal.add(copy);
        }
        call(postJson(RULES, Map.of("rules", proposal.subList(0, 2)))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("GRADE_RULES"));

        JsonNode waiting = body(call(postJson(RULES, Map.of("rules", proposal))).andExpect(status().isCreated())).get("pending");
        long id = waiting.get("id").asLong();
        assertThat(waiting.get("mine").asBoolean()).isTrue();
        assertThat(priceFactor("B")).isEqualByComparingTo("0.85");
        call(postJson(RULES, Map.of("rules", proposal))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPROVAL_PENDING"));
        call(postJson(RULES + "/{id}/approve", Map.of(), id)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        signInAs("ADMIN");
        call(postJson(RULES + "/{id}/approve", Map.of(), id)).andExpect(status().isOk()).andExpect(jsonPath("$.pending").doesNotExist());
        assertThat(priceFactor("B")).isEqualByComparingTo("0.80");

        // A rejected proposal changes nothing.
        proposal.stream().filter(r -> "B".equals(r.get("grade"))).forEach(r -> r.put("priceFactor", 0.70));
        long next = body(call(postJson(RULES, Map.of("rules", proposal))).andExpect(status().isCreated())).get("pending").get("id").asLong();
        call(postJson(RULES + "/{id}/reject", Map.of("reason", "Kept as it is"), next)).andExpect(status().isOk());
        assertThat(priceFactor("B")).isEqualByComparingTo("0.80");
        call(postJson(RULES + "/{id}/approve", Map.of(), next)).andExpect(status().isConflict());

        // Put the seeded factor back: other tests share this database.
        jdbc.update("UPDATE admin.grade_rule_sets SET status = 'REJECTED' WHERE id = ?", id);
    }

    @Test
    void theRegisterShowsWhoProtectedASpeciesAndWhatWasRefused() throws Exception {
        signInAs("ADMIN");
        String code = "P" + tag;
        JsonNode species = body(call(postJson(SPECIES, species(code, false, null))).andExpect(status().isCreated()));
        call(postJson(LIST, Map.of("name", code, "status", "PROTECTED", "authority", "FOREST", "reference", "Ordinance s.20")))
                .andExpect(status().isCreated());

        // BR-02: the species form cannot switch the register's protection off.
        JsonNode current = body(call(getJson(SPECIES + "/{code}", code)).andExpect(status().isOk()));
        call(putJson(SPECIES + "/{code}", species(code, false, current.get("version").asLong()), code)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROTECTED_BY_REGISTER"));

        attempts.record(species.get("id").asLong(), ProtectedAttemptLog.Source.FELLING_PERMIT, "Site");
        JsonNode row = registerRow(code);
        assertThat(row.get("status").asText()).isEqualTo("PROTECTED");
        assertThat(row.get("legalReference").asText()).isEqualTo("Ordinance s.20");
        assertThat(row.get("since").asText()).isNotBlank();
        assertThat(row.get("approvedBy").asText()).isNotBlank();
        assertThat(row.get("blockedAttempts").asLong()).isEqualTo(1);

        // Flagged in master data only: it is listed, without a register entry.
        String flagged = "F" + tag;
        call(postJson(SPECIES, species(flagged, true, null))).andExpect(status().isCreated());
        JsonNode unlisted = registerRow(flagged);
        assertThat(unlisted.has("entryId")).isFalse();
        assertThat(unlisted.get("status").asText()).isEqualTo("PROTECTED");
    }

    private JsonNode registerRow(String code) throws Exception {
        for (JsonNode row : body(call(getJson(REGISTER)).andExpect(status().isOk()))) {
            if (code.equals(row.get("code").asText())) {
                return row;
            }
        }
        throw new AssertionError(code + " is not on the register");
    }

    private java.math.BigDecimal priceFactor(String code) throws Exception {
        for (JsonNode grade : body(call(getJson(GRADES)).andExpect(status().isOk()))) {
            if (code.equals(grade.get("code").asText())) {
                return grade.get("priceFactor").decimalValue();
            }
        }
        throw new AssertionError("No grade " + code);
    }

    private static Map<String, Object> grade(String code, String name, String appliesTo, Long version) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("name", name);
        m.put("appliesTo", appliesTo);
        if (version != null) {
            m.put("version", version);
        }
        return m;
    }

    private static Map<String, Object> species(String code, boolean isProtected, Long version) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("nameEn", code);
        m.put("scientificName", "Testum " + code);
        m.put("tradeGroup", "CLASS_1");
        m.put("airDryDensity", 700);
        m.put("yieldTargetPct", 50);
        m.put("allowedGrades", List.of("A"));
        m.put("protectedSpecies", isProtected);
        m.put("specialPermit", false);
        m.put("legalReference", isProtected ? "Circular 1" : null);
        if (version != null) {
            m.put("version", version);
        }
        return m;
    }
}
