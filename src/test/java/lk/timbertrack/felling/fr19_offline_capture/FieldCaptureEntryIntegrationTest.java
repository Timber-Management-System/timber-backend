package lk.timbertrack.felling.fr19_offline_capture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-19 entries sent one by one from the capture page: tree surveys, felling logs (BR-01 quota) and log tags. */
class FieldCaptureEntryIntegrationTest extends ApiTestBase {

    private static final String ENTRIES = "/api/v1/field-capture/entries";
    /**
     * A 1 x 1 green PNG. Its bytes differ from the other tests' PNGs on purpose: stored files are shared by content,
     * so the same bytes would reuse another test's file and its name.
     */
    private static final String PHOTO = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGPQqzUCAAG6AN7Eir+IAAAAAElFTkSuQmCC";

    private String tag;
    private long lot;
    private String speciesCode;
    private String permitNo;
    private String treeTag;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-F" + tag, today.minusYears(1), today.plusYears(1));
        long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "F-" + tag,
                "Sinharaja " + tag);
        lot = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'L1') RETURNING id", Long.class, site);
        speciesCode = "FT" + tag;
        long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name, name_si) VALUES (?, ?, 'තේක්ක') RETURNING id",
                Long.class, speciesCode, "Teak " + tag);
        permitNo = "FP-F" + tag;
        long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 10, 'SMALIAN') RETURNING id
                """, Long.class, permitNo, licence, site, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 10)", permit, species);
        jdbc.update("INSERT INTO licence.permit_lots (permit_id, lot_id) VALUES (?, ?)", permit, lot);
        jdbc.update("INSERT INTO felling.work_orders (wo_no, status, lot_id, permit_id) VALUES (?, 'IN_PROGRESS', ?, ?)",
                "WO-F-" + tag, lot, permit);
        treeTag = "TRE-F" + tag;
        jdbc.update("INSERT INTO site.trees (tag_no, lot_id, species_id, girth_cm, height_m, status) VALUES (?, ?, ?, 150, 20, 'APPROVED')",
                treeTag, lot, species);
        signInAs("FIELD_TEAM");
    }

    private Map<String, Object> entry(String kind, String recordId, Map<String, Object> data) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("clientId", UUID.randomUUID().toString());
        m.put("kind", kind);
        m.put("recordId", recordId);
        m.put("siteId", String.valueOf(lot));
        m.put("permitRef", permitNo);
        m.put("savedAt", Instant.now().toString());
        m.put("data", data);
        return m;
    }

    private Map<String, Object> log(String logNo, double lengthM, double volumeM3) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("treeId", treeTag);
        data.put("speciesCode", speciesCode);
        data.put("lengthM", lengthM);
        data.put("midGirthCm", 140);
        data.put("volumeM3", volumeM3);
        data.put("gps", Map.of("lat", 6.4, "lng", 80.5, "accuracyM", 8, "capturedAt", Instant.now().toString()));
        return entry("FELLING_LOG", logNo, data);
    }

    @Test
    void aTreeSurveyIsSavedOnceWithItsPhoto() throws Exception {
        Map<String, Object> survey = entry("TREE_SURVEY", "TMP-0007", Map.of("speciesCode", speciesCode, "girthCm", 120, "heightM", 18,
                "volumeM3", 1.2, "gps", Map.of("lat", 6.41, "lng", 80.52, "accuracyM", 6, "capturedAt", Instant.now().toString())));
        survey.put("photo", PHOTO);
        JsonNode first = body(call(postJson(ENTRIES, survey)).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("SYNCED")));
        String serverRef = first.get("serverRef").asText();
        // A send retried after a dropped connection gets the same answer and saves nothing twice.
        call(postJson(ENTRIES, survey)).andExpect(status().isOk()).andExpect(jsonPath("$.serverRef").value(serverRef));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.trees WHERE lot_id = ? AND notes = 'Captured offline as TMP-0007'",
                Integer.class, lot)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE tag_no = ?", String.class, serverRef))
                .isEqualTo("PENDING_APPROVAL");
        call(getJson("/api/v1/site-tree/trees/{id}", jdbc.queryForObject("SELECT id FROM site.trees WHERE tag_no = ?", Long.class, serverRef)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.photoFileId").isNotEmpty());
    }

    @Test
    void logsCountAgainstTheQuotaAndClashesAreNeverOverwritten() throws Exception {
        String logNo = "LG-" + tag;
        call(postJson(ENTRIES, log(logNo, 4.2, 3))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("SYNCED")).andExpect(jsonPath("$.serverRef").value(logNo));
        assertThat(jdbc.queryForObject("SELECT status FROM site.trees WHERE tag_no = ?", String.class, treeTag)).isEqualTo("FELLED");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM felling.logs l JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  JOIN site.trees t ON t.id = ft.tree_id WHERE l.log_no = ? AND t.tag_no = ?""", Integer.class, logNo, treeTag)).isEqualTo(1);

        // The same log id from another phone: the server's copy is shown, not overwritten.
        Map<String, Object> clash = log(logNo, 5.0, 3);
        call(postJson(ENTRIES, clash)).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("CONFLICT"))
                .andExpect(jsonPath("$.conflict.serverValues.lengthM").value(4.2))
                .andExpect(jsonPath("$.conflict.serverValues.treeId").value(treeTag))
                .andExpect(jsonPath("$.conflict.serverSavedBy").value("Test FIELD_TEAM"));
        // "Keep mine": the phone's values replace the server's, with an audit row.
        call(postJson(ENTRIES + "/{id}/resolve", Map.of("resolution", "KEEP_DEVICE"), clash.get("clientId"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("SYNCED"));
        assertThat(jdbc.queryForObject("SELECT length_m FROM felling.logs WHERE log_no = ?", Double.class, logNo)).isEqualTo(5.0);
        call(postJson(ENTRIES + "/{id}/resolve", Map.of("resolution", "KEEP_DEVICE"), clash.get("clientId")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // BR-01: 3 of 10 m3 used, so an 8 m3 log is held and nothing is saved.
        Map<String, Object> big = log("LG-B" + tag, 6, 8);
        call(postJson(ENTRIES, big)).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("QUOTA_HOLD"))
                .andExpect(jsonPath("$.quota.permitRef").value(permitNo)).andExpect(jsonPath("$.quota.entryVolumeM3").value(8))
                .andExpect(jsonPath("$.quota.quotaLeftM3").value(7));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM felling.logs WHERE log_no = ?", Integer.class, "LG-B" + tag)).isZero();
        call(postJson(ENTRIES, big)).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("QUOTA_HOLD"));

        call(postJson(ENTRIES + "/{id}/notify-compliance", Map.of(), big.get("clientId"))).andExpect(status().isNoContent());
        call(postJson(ENTRIES + "/{id}/notify-compliance", Map.of(), big.get("clientId"))).andExpect(status().isNoContent());
        long entryId = jdbc.queryForObject("SELECT id FROM felling.field_sync_entries WHERE client_uuid = ?::uuid", Long.class,
                big.get("clientId"));
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT created_at) FROM admin.notifications WHERE source_type = ? AND source_id = ?",
                Integer.class, "felling.field_sync_entries", entryId)).isEqualTo(1);

        // Reference data shows the quota left and the species' Sinhala name for the phone.
        call(getJson("/api/v1/field-capture/reference")).andExpect(status().isOk())
                .andExpect(jsonPath("$.permits[?(@.permitNo == '" + permitNo + "')].quotaLeftM3").value(7.0))
                .andExpect(jsonPath("$.species[?(@.code == '" + speciesCode + "')].nameSi").value("තේක්ක"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void tagsGoOnSavedLogsAndUnknownThingsAreRefused() throws Exception {
        String logNo = "LG-T" + tag;
        call(postJson(ENTRIES, entry("LOG_TAG", logNo, Map.of("tagCode", "QR-" + tag, "treeId", treeTag))))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_LOG"));
        call(postJson(ENTRIES, log(logNo, 4, 2))).andExpect(status().isOk()).andExpect(jsonPath("$.result").value("SYNCED"));
        call(postJson(ENTRIES, entry("LOG_TAG", logNo, Map.of("tagCode", "QR-" + tag, "treeId", treeTag)))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("SYNCED"));
        assertThat(jdbc.queryForObject("SELECT qr_code FROM felling.logs WHERE log_no = ?", String.class, logNo)).isEqualTo("QR-" + tag);
        call(postJson(ENTRIES, entry("LOG_TAG", logNo, Map.of("tagCode", "QR-OTHER" + tag, "treeId", treeTag)))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("CONFLICT")).andExpect(jsonPath("$.conflict.serverValues.tagCode").value("QR-" + tag));

        Map<String, Object> unknownTree = log("LG-U" + tag, 4, 1);
        ((Map<String, Object>) unknownTree.get("data")).put("treeId", "TMP-0001");
        call(postJson(ENTRIES, unknownTree)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_TREE"));
        assertThat(jdbc.queryForObject("SELECT status FROM felling.field_sync_entries WHERE client_uuid = ?::uuid", String.class,
                unknownTree.get("clientId"))).isEqualTo("FAILED");
    }
}
