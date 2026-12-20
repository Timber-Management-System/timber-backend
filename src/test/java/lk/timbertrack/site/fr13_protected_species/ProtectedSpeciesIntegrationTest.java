package lk.timbertrack.site.fr13_protected_species;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProtectedSpeciesIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/site-tree/protected-species";

    private String tag;
    private String ironwood;
    private long lotId;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        ironwood = "Ironwood " + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, scientific_name, is_protected) VALUES (?, ?, 'Mesua ferrea', false)",
                "IW" + tag, ironwood);
        signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", "Galle Fringe " + tag);
        lot.put("lotNumber", "Lot 2");
        lot.put("district", "Galle");
        lot.put("owner", "W. Jayawardena");
        lot.put("ownershipType", "PRIVATE");
        lot.put("area", 3.1);
        lot.put("latitude", 6.3012);
        lot.put("longitude", 80.3234);
        lotId = body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();
    }

    private String survey() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteLotId", lotId);
        m.put("species", ironwood);
        m.put("girth", 150);
        m.put("height", 18);
        m.put("latitude", 6.3013);
        m.put("longitude", 80.3236);
        return body(call(postJson("/api/v1/site-tree/trees", m)).andExpect(status().isCreated())).get("status").asText();
    }

    private Map<String, Object> entry(String name, String status, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("scientificName", "");
        m.put("status", status);
        m.put("authority", "FOREST");
        m.put("reference", "Forest Ordinance s.21");
        m.put("reason", reason);
        return m;
    }

    private int treesIn(String status) {
        return jdbc.queryForObject("SELECT count(*) FROM site.trees t JOIN admin.species s ON s.id = t.species_id WHERE s.code = ? AND t.status = ?",
                Integer.class, "IW" + tag, status);
    }

    private boolean masterFlag() {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT is_protected FROM admin.species WHERE code = ?", Boolean.class, "IW" + tag));
    }

    @Test
    void listDrivesBr02ForTrees() throws Exception {
        signInAs("FIELD_TEAM");
        assertThat(survey()).isEqualTo("PENDING_APPROVAL");
        assertThat(survey()).isEqualTo("PENDING_APPROVAL");
        call(postJson(BASE, entry(ironwood, "RESTRICTED", null))).andExpect(status().isForbidden());

        signInAs("FORESTRY_SUPERVISOR");
        JsonNode added = body(call(postJson(BASE, entry("iw" + tag.toLowerCase(), "RESTRICTED", null))).andExpect(status().isCreated()));
        long id = added.get("id").asLong();
        assertThat(added.get("name").asText()).isEqualTo(ironwood);
        assertThat(added.get("scientificName").asText()).isEqualTo("Mesua ferrea");
        assertThat(added.get("treesFlagged").asInt()).isEqualTo(2);
        assertThat(added.get("history").get(0).get("action").asText()).isEqualTo("ADDED");
        assertThat(treesIn("PENDING_APPROVAL")).isEqualTo(2);
        assertThat(masterFlag()).isFalse();

        call(postJson(BASE, entry(ironwood, "PROTECTED", null))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE"));
        call(postJson(BASE, entry("Dragon tree " + tag, "PROTECTED", null)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_SPECIES"));
        call(putJson(BASE + "/{id}", entry(ironwood, "PROTECTED", "short"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));

        // Becoming PROTECTED flags the pending trees and sets the master data flag the survey reads.
        Map<String, Object> protect = entry(ironwood, "PROTECTED", "Gazette 2026/41 lists it as protected");
        protect.put("version", added.get("version").asLong());
        JsonNode prot = body(call(putJson(BASE + "/{id}", protect, id)).andExpect(status().isOk()));
        assertThat(prot.get("history").get(1).get("from").asText()).isEqualTo("RESTRICTED");
        assertThat(prot.get("history").get(1).get("to").asText()).isEqualTo("PROTECTED");
        assertThat(treesIn("PROTECTED")).isEqualTo(2);
        assertThat(masterFlag()).isTrue();
        call(putJson(BASE + "/{id}", protect, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        signInAs("FIELD_TEAM");
        assertThat(survey()).isEqualTo("PROTECTED");

        // Delisting sends the protected trees back for approval.
        signInAs("FORESTRY_SUPERVISOR");
        JsonNode delisted = body(call(putJson(BASE + "/{id}", entry(ironwood, "DELISTED", "Removed from the schedule by circular 7/2026"), id))
                .andExpect(status().isOk()));
        assertThat(delisted.get("status").asText()).isEqualTo("DELISTED");
        assertThat(treesIn("PENDING_APPROVAL")).isEqualTo(3);
        assertThat(masterFlag()).isFalse();
        assertThat(jdbc.queryForObject("SELECT active FROM site.protected_species WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.protected_species_events WHERE protected_species_id = ? AND event = 'TREE_FLAGGED'",
                Integer.class, id)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.protected_species_events WHERE protected_species_id = ? AND event = 'TREE_RELEASED'",
                Integer.class, id)).isEqualTo(3);

        JsonNode page = body(call(getJson(BASE + "?q={q}&status=DELISTED", tag)).andExpect(status().isOk()));
        assertThat(page.get("totalItems").asInt()).isEqualTo(1);
        assertThat(page.get("items").get(0).get("history").size()).isEqualTo(3);
    }
}
