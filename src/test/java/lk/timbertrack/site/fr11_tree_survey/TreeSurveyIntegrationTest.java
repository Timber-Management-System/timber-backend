package lk.timbertrack.site.fr11_tree_survey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

class TreeSurveyIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/site-tree/trees";
    /** The smallest valid PNG (1 x 1 pixel). */
    private static final byte[] PNG = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    @Autowired
    TreeSurveyService trees;

    private String tag;
    private String site;
    private long lotId;
    private String teak;
    private String ebony;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        site = "Kegalle Block " + tag;
        teak = "Teak " + tag;
        ebony = "Ebony " + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false), (?, ?, true)",
                "TK" + tag, teak, "EB" + tag, ebony);
        signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", site);
        lot.put("lotNumber", "Lot 4");
        lot.put("district", "Kegalle");
        lot.put("owner", "State forest");
        lot.put("ownershipType", "STATE");
        lot.put("area", 8);
        lot.put("latitude", 7.0447);
        lot.put("longitude", 80.2551);
        lotId = body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> tree(Object lot, String species, Object girth, Object height) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteLotId", lot);
        m.put("species", species);
        m.put("girth", girth);
        m.put("height", height);
        m.put("latitude", 7.0449);
        m.put("longitude", 80.2553);
        m.put("photo", "tree.jpg");
        m.put("notes", "Straight bole");
        return m;
    }

    @Test
    void surveyCorrectProtectAndPhoto() throws Exception {
        long surveyor = signInAs("FIELD_TEAM");
        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("lots").findValuesAsText("id")).contains(String.valueOf(lotId));
        assertThat(options.get("species").findValuesAsText("name")).contains(teak, ebony);

        JsonNode created = body(call(postJson(BASE, tree(lotId, teak, 180, 22))).andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        assertThat(created.get("treeId").asText()).startsWith("TREE-");
        assertThat(created.get("status").asText()).isEqualTo("PENDING_APPROVAL");
        assertThat(created.get("siteLot").asText()).isEqualTo(site + " / Lot 4");
        // 1.8 m girth, 22 m high: (1.8^2 / 4pi) x 22 x 0.5 = 2.836 m3
        assertThat(created.get("volume").decimalValue()).isEqualByComparingTo(new BigDecimal("2.836"));
        String surveyorName = jdbc.queryForObject("SELECT full_name FROM auth.users WHERE id = ?", String.class, surveyor);
        assertThat(created.get("surveyedBy").asText()).isEqualTo(surveyorName);

        // BR-02: a protected species is saved as PROTECTED.
        JsonNode prot = body(call(postJson(BASE, tree(lotId, "eb" + tag.toLowerCase(), 240, 25))).andExpect(status().isCreated()));
        assertThat(prot.get("status").asText()).isEqualTo("PROTECTED");
        assertThat(prot.get("protectedSpecies").asBoolean()).isTrue();

        call(postJson(BASE, tree(lotId, "Unicorn " + tag, 100, 10)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_SPECIES"));
        call(postJson(BASE, tree(999999999L, teak, 100, 10)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_LOT"));
        call(postJson(BASE, tree(lotId, teak, 0, 10))).andExpect(status().isBadRequest());

        // Correct a pending tree; stale versions are refused.
        Map<String, Object> fix = tree(lotId, teak, 200, 22);
        fix.put("version", created.get("version").asLong());
        JsonNode fixed = body(call(putJson(BASE + "/{id}", fix, id)).andExpect(status().isOk()));
        assertThat(fixed.get("girth").decimalValue()).isEqualByComparingTo("200");
        call(putJson(BASE + "/{id}", fix, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // FR-12 approves through the service; an approved tree is no longer edited here.
        trees.changeStatus(id, Set.of("PENDING_APPROVAL"), "APPROVED", "APPROVE", Map.of());
        call(putJson(BASE + "/{id}", tree(lotId, teak, 210, 22), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        // Photo upload and download.
        call(multipart(BASE + "/{id}/photo", id).file(new MockMultipartFile("file", "tree-" + tag + ".png", "image/png", PNG)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.photo").value("tree-" + tag + ".png"));
        call(getJson(BASE + "/{id}/photo", id)).andExpect(status().isOk());
        call(getJson(BASE + "/{id}/photo", prot.get("id").asLong())).andExpect(status().isNotFound());

        // Filters.
        JsonNode page = body(call(getJson(BASE + "?siteLotId={lot}&status=PROTECTED", lotId)).andExpect(status().isOk()));
        assertThat(page.get("totalItems").asInt()).isEqualTo(1);
        assertThat(body(call(getJson(BASE + "?species={s}&surveyedBy={by}", teak, surveyorName))).get("totalItems").asInt()).isEqualTo(1);

        // FR-10: the lot is ACTIVE now that it has trees, and a closed lot takes no more trees.
        signInAs("FORESTRY_SUPERVISOR");
        assertThat(body(call(getJson("/api/v1/site-tree/site-lots/{id}", lotId))).get("treeCount").asInt()).isEqualTo(2);
        call(postJson("/api/v1/site-tree/site-lots/{id}/close", Map.of("reason", "Survey and felling finished"), lotId))
                .andExpect(status().isOk());
        call(postJson(BASE, tree(lotId, teak, 100, 10))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOT_CLOSED"));
    }

    @Test
    void importCsvSavesAllOrNothing() throws Exception {
        signInAs("FIELD_TEAM");
        String bad = "site,lot,species,girth_cm,height_m,latitude,longitude,notes\n"
                + site + ",Lot 4," + teak + ",150,20,7.04,80.25,ok\n"
                + site + ",Lot 9," + teak + ",150,20,7.04,80.25,no such lot\n"
                + site + ",Lot 4," + teak + ",abc,20,7.04,80.25,bad girth\n";
        JsonNode failed = body(call(multipart(BASE + "/import").file(csv(bad))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IMPORT_FAILED")));
        assertThat(failed.get("details").get("errors").findValuesAsText("row")).containsExactly("3", "4");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.trees WHERE lot_id = ?", Integer.class, lotId)).isZero();

        String good = "Site,Lot,Species,Girth_cm,Height_m,Latitude,Longitude,Notes\n"
                + "\"" + site + "\",Lot 4," + teak + ",150,20,7.04,80.25,\"near the stream, north side\"\n"
                + site + ",lot 4," + ebony + ",210,24,7.05,80.26,\n";
        JsonNode ok = body(call(multipart(BASE + "/import").file(csv(good))).andExpect(status().isCreated()));
        assertThat(ok.get("imported").asInt()).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT notes FROM site.trees WHERE tag_no = ?", String.class, ok.get("treeIds").get(0).asText()))
                .isEqualTo("near the stream, north side");
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE tag_no = ?", String.class, ok.get("treeIds").get(1).asText()))
                .isEqualTo("PROTECTED");
    }

    private static MockMultipartFile csv(String text) {
        return new MockMultipartFile("file", "survey.csv", "text/csv", text.getBytes(StandardCharsets.UTF_8));
    }
}
