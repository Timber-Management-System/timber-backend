package lk.timbertrack.admin.fr57_master_data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

class MasterDataIntegrationTest extends ApiTestBase {

    private static Map<String, Object> species(String code, boolean isProtected) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("scientificName", "Diospyros ebenum");
        m.put("nameEn", "Ebony " + code);
        m.put("nameSi", "කළුවර");
        m.put("nameTa", "");
        m.put("tradeGroup", "Hardwood – class 1");
        m.put("airDryDensity", 1100);
        m.put("yieldTargetPct", 55.5);
        m.put("allowedGrades", List.of("A", "B"));
        m.put("protectedSpecies", isProtected);
        m.put("specialPermit", false);
        m.put("legalReference", "Forest Conservation Ordinance");
        return m;
    }

    private static String code() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    @Test
    void speciesLifecycleByCode() throws Exception {
        signInAs("ADMIN");
        String code = code();
        JsonNode created = body(call(postJson("/api/v1/master-data/species", species(code.toLowerCase(), true)))
                .andExpect(status().isCreated()));
        assertThat(created.get("code").asText()).isEqualTo(code);
        assertThat(created.get("nameSi").asText()).isEqualTo("කළුවර");
        assertThat(created.path("nameTa").isMissingNode()).isTrue();
        assertThat(created.get("protectedSpecies").asBoolean()).isTrue();
        assertThat(created.get("specialPermit").asBoolean()).isTrue(); // protected always needs a special permit
        assertThat(created.get("allowedGrades")).hasSize(2);
        assertThat(created.get("usage").get("fellingPermits").asLong()).isZero();

        call(postJson("/api/v1/master-data/species", species(code, false)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_CODE"));

        Map<String, Object> edit = species(code, false);
        edit.put("nameEn", "Black ebony");
        JsonNode updated = body(call(putJson("/api/v1/master-data/species/{c}", edit, code)).andExpect(status().isOk()));
        assertThat(updated.get("nameEn").asText()).isEqualTo("Black ebony");
        assertThat(updated.get("protectedSpecies").asBoolean()).isFalse();
        Map<String, Object> stale = species(code, false);
        stale.put("version", 0);
        call(putJson("/api/v1/master-data/species/{c}", stale, code))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        Map<String, Object> renamed = species(code(), false);
        call(putJson("/api/v1/master-data/species/{c}", renamed, code)).andExpect(status().isBadRequest());

        call(postJson("/api/v1/master-data/species/{c}/deactivate", Map.of("reason", " "), code)).andExpect(status().isBadRequest());
        JsonNode off = body(call(postJson("/api/v1/master-data/species/{c}/deactivate", Map.of("reason", "Not traded"), code))
                .andExpect(status().isOk()));
        assertThat(off.get("active").asBoolean()).isFalse();
        assertThat(off.get("deactivationReason").asText()).isEqualTo("Not traded");
        call(postJson("/api/v1/master-data/species", species(code, false))).andExpect(status().isConflict()); // never reused

        JsonNode inactive = body(call(getJson("/api/v1/master-data/species?status=inactive&q={c}", code)));
        assertThat(inactive.get("totalItems").asLong()).isEqualTo(1);
        assertThat(body(call(getJson("/api/v1/master-data/species?status=active&q={c}", code))).get("totalItems").asLong()).isZero();

        JsonNode on = body(call(postJson("/api/v1/master-data/species/{c}/reactivate", null, code)).andExpect(status().isOk()));
        assertThat(on.get("active").asBoolean()).isTrue();
        assertThat(on.path("deactivationReason").isMissingNode()).isTrue();

        Integer audits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'admin.species' AND entity_id = ?",
                Integer.class, created.get("id").asLong());
        assertThat(audits).isEqualTo(4); // create, update, deactivate, reactivate
    }

    @Test
    void speciesInUseCannotBeDeactivatedAndEveryoneCanRead() throws Exception {
        signInAs("ADMIN");
        String code = code();
        long id = body(call(postJson("/api/v1/master-data/species", species(code, false)))).get("id").asLong();
        jdbc.update("INSERT INTO inventory.stock_items (item_code, item_type, species_id, location_id, on_hand_m3) "
                + "SELECT ?, 'LOG', ?, id, 2.5 FROM inventory.locations WHERE code = 'YARD-01'", "SI-" + code, id);
        call(postJson("/api/v1/master-data/species/{c}/deactivate", Map.of("reason", "x"), code))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SPECIES_IN_USE"));

        signInAs("FIELD_TEAM");
        JsonNode one = body(call(getJson("/api/v1/master-data/species/{c}", code)).andExpect(status().isOk()));
        assertThat(one.get("usage").get("stockItems").asLong()).isEqualTo(1);
        call(getJson("/api/v1/master-data/species/summary")).andExpect(status().isOk());
        call(postJson("/api/v1/master-data/species", species(code(), false))).andExpect(status().isForbidden());
        call(getJson("/api/v1/master-data/species/NOPE-1")).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void volumeSettingsLockAfterTheFirstLog() throws Exception {
        signInAs("ADMIN");
        JsonNode current = body(call(getJson("/api/v1/master-data/volume-settings")).andExpect(status().isOk()));
        assertThat(current.get("method").asText()).isEqualTo("SMALIAN");
        assertThat(current.get("barkBasis").asText()).isEqualTo("UNDER_BARK");

        Map<String, Object> huber = Map.of("method", "HUBER", "barkBasis", "UNDER_BARK", "volumeUnit", "M3_CFT",
                "diameterUnit", "CM", "byProductsCountAs", "WASTAGE");
        if (current.path("lockedSince").isMissingNode()) {
            JsonNode saved = body(call(putJson("/api/v1/master-data/volume-settings", huber)).andExpect(status().isOk()));
            assertThat(saved.get("method").asText()).isEqualTo("HUBER");
            assertThat(saved.get("volumeUnit").asText()).isEqualTo("M3_CFT");
        }

        // A first log locks the method, bark basis and diameter unit (BR-13). Rolled back with the test.
        jdbc.execute("SET LOCAL session_replication_role = replica");
        jdbc.update("INSERT INTO felling.logs (log_no, felled_tree_id) VALUES ('LOG-LOCK-TEST', -1)");
        JsonNode locked = body(call(getJson("/api/v1/master-data/volume-settings")));
        assertThat(locked.path("lockedSince").isMissingNode()).isFalse();

        Map<String, Object> newton = new LinkedHashMap<>(Map.of("method", "NEWTON", "barkBasis", locked.get("barkBasis").asText(),
                "volumeUnit", "M3", "diameterUnit", locked.get("diameterUnit").asText(), "byProductsCountAs", "BY_PRODUCT"));
        call(putJson("/api/v1/master-data/volume-settings", newton))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VOLUME_SETTINGS_LOCKED"));
        newton.put("method", locked.get("method").asText());
        JsonNode unitsOnly = body(call(putJson("/api/v1/master-data/volume-settings", newton)).andExpect(status().isOk()));
        assertThat(unitsOnly.get("volumeUnit").asText()).isEqualTo("M3");

        call(putJson("/api/v1/master-data/volume-settings", Map.of("method", "HOPPUS", "barkBasis", "UNDER_BARK", "volumeUnit", "M3",
                "diameterUnit", "CM", "byProductsCountAs", "WASTAGE"))).andExpect(status().isBadRequest());
        signInAs("SALES");
        call(putJson("/api/v1/master-data/volume-settings", newton)).andExpect(status().isForbidden());
    }
}
