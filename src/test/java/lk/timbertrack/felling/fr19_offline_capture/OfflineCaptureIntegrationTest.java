package lk.timbertrack.felling.fr19_offline_capture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OfflineCaptureIntegrationTest extends ApiTestBase {

    private static final String REFERENCE = "/api/v1/field-capture/reference";
    private static final String SYNC = "/api/v1/field-capture/sync";
    private static final String ENTRIES = "/api/v1/field-capture/entries";

    private String tag;
    private long speciesId;
    private long workOrderId;
    private LocalDate today;

    private String site;
    private long lotId;

    @BeforeEach
    void data() throws Exception {
        today = CompanyClock.today();
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        site = "Ratnapura Block " + tag;
        speciesId = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class,
                "OC" + tag, "Mahogany " + tag);
        workOrderId = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, status) VALUES (?, 'IN_PROGRESS') RETURNING id",
                Long.class, "WO-OC-" + tag);
        signInAs("FORESTRY_SUPERVISOR");
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", site);
        lot.put("lotNumber", "Lot 1");
        lot.put("district", "Ratnapura");
        lot.put("owner", "State forest");
        lot.put("ownershipType", "STATE");
        lot.put("area", 5);
        lot.put("latitude", 6.6828);
        lot.put("longitude", 80.3992);
        lotId = body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();
        signInAs("FIELD_TEAM");
    }

    private long tree(Long lot, String status) {
        return jdbc.queryForObject("INSERT INTO site.trees (tag_no, lot_id, species_id, status) VALUES (?, ?, ?, ?) RETURNING id", Long.class,
                "TREE-OC-" + UUID.randomUUID().toString().substring(0, 8), lot == null ? lotId : lot, speciesId, status);
    }

    private Map<String, Object> felledTree(UUID uuid, Long treeId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (workOrderId > 0) {
            payload.put("workOrderId", workOrderId);
        }
        payload.put("treeId", treeId);
        payload.put("speciesId", speciesId);
        payload.put("felledOn", today.toString());
        payload.put("totalVolumeM3", 1.25);
        return entry(uuid, "FELLED_TREE", payload);
    }

    private Map<String, Object> log(UUID uuid, UUID treeEntry) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("felledTreeClientUuid", treeEntry.toString());
        payload.put("speciesId", speciesId);
        payload.put("lengthM", 4.2);
        payload.put("midGirthCm", 120);
        return entry(uuid, "LOG", payload);
    }

    private static Map<String, Object> entry(UUID uuid, String type, Map<String, Object> payload) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("clientUuid", uuid.toString());
        m.put("entityType", type);
        m.put("payload", payload);
        m.put("capturedAt", java.time.Instant.now().toString());
        return m;
    }

    private JsonNode sync(List<Map<String, Object>> entries) throws Exception {
        return body(call(postJson(SYNC, Map.of("deviceId", "phone-" + tag, "entries", entries))).andExpect(status().isOk()));
    }

    // ---- sync ---------------------------------------------------------------------------------------------------

    @Test
    void felledTreeAndItsLogSyncOnceEvenWhenSentTwice() throws Exception {
        UUID treeEntry = UUID.randomUUID();
        UUID logEntry = UUID.randomUUID();
        List<Map<String, Object>> batch = List.of(felledTree(treeEntry, tree(null, "APPROVED")), log(logEntry, treeEntry));

        JsonNode first = sync(batch);
        assertThat(first.get("synced").asInt()).isEqualTo(2);
        JsonNode treeResult = first.get("results").get(0);
        JsonNode logResult = first.get("results").get(1);
        assertThat(treeResult.get("status").asText()).isEqualTo("SYNCED");
        assertThat(logResult.get("status").asText()).isEqualTo("SYNCED");
        long felledTreeId = treeResult.get("resultId").asLong();
        long logId = logResult.get("resultId").asLong();

        // The server rows keep the phone's id and the link from the log to its tree (BR-03).
        assertThat(jdbc.queryForObject("SELECT client_uuid FROM felling.felled_trees WHERE id = ?", UUID.class, felledTreeId))
                .isEqualTo(treeEntry);
        assertThat(jdbc.queryForObject("SELECT felled_tree_id FROM felling.logs WHERE id = ?", Long.class, logId)).isEqualTo(felledTreeId);

        // Sent again (the phone lost the answer): the stored results come back, nothing is created twice.
        JsonNode again = sync(batch);
        assertThat(again.get("synced").asInt()).isEqualTo(2);
        assertThat(again.get("results").get(0).get("replayed").asBoolean()).isTrue();
        assertThat(again.get("results").get(0).get("resultId").asLong()).isEqualTo(felledTreeId);
        assertThat(again.get("results").get(1).get("resultId").asLong()).isEqualTo(logId);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM felling.logs WHERE felled_tree_id = ?", Long.class, felledTreeId)).isEqualTo(1);

        // The receipts are listed for their owner only.
        call(getJson(ENTRIES + "?clientUuid={u}", treeEntry)).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("SYNCED")).andExpect(jsonPath("$.items[0].deviceId").value("phone-" + tag));
        signInAs("FIELD_TEAM");
        call(getJson(ENTRIES + "?clientUuid={u}", treeEntry)).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void oneBadEntryDoesNotStopTheOthers() throws Exception {
        UUID bad = UUID.randomUUID();
        UUID good = UUID.randomUUID();
        Map<String, Object> noWorkOrder = felledTree(bad, tree(null, "APPROVED"));
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) noWorkOrder.get("payload");
        payload.remove("workOrderId");

        JsonNode result = sync(List.of(noWorkOrder, felledTree(good, tree(null, "APPROVED"))));
        assertThat(result.get("failed").asInt()).isEqualTo(1);
        assertThat(result.get("synced").asInt()).isEqualTo(1);
        JsonNode failed = result.get("results").get(0);
        assertThat(failed.get("status").asText()).isEqualTo("FAILED");
        assertThat(failed.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(failed.get("message").asText()).contains("workOrderId");

        // The failure is stored and replayed with its code.
        JsonNode again = sync(List.of(noWorkOrder));
        assertThat(again.get("results").get(0).get("status").asText()).isEqualTo("FAILED");
        assertThat(again.get("results").get(0).get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(again.get("results").get(0).get("replayed").asBoolean()).isTrue();
    }

    @Test
    void aTreeFelledTwiceIsAConflictNotAnOverwrite() throws Exception {
        long treeId = tree(null, "APPROVED");
        JsonNode first = sync(List.of(felledTree(UUID.randomUUID(), treeId)));
        assertThat(first.get("synced").asInt()).isEqualTo(1);

        JsonNode second = sync(List.of(felledTree(UUID.randomUUID(), treeId)));
        JsonNode result = second.get("results").get(0);
        assertThat(result.get("status").asText()).isEqualTo("CONFLICT");
        assertThat(result.get("code").asText()).isEqualTo("DATA_CONFLICT");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM felling.felled_trees WHERE tree_id = ?", Long.class, treeId)).isEqualTo(1);
    }

    @Test
    void aLogWaitsForItsTree() throws Exception {
        UUID treeEntry = UUID.randomUUID();
        UUID logEntry = UUID.randomUUID();

        JsonNode early = sync(List.of(log(logEntry, treeEntry)));
        assertThat(early.get("pending").asInt()).isEqualTo(1);
        assertThat(early.get("results").get(0).get("code").asText()).isEqualTo("PARENT_NOT_SYNCED");

        sync(List.of(felledTree(treeEntry, tree(null, "APPROVED"))));
        JsonNode later = sync(List.of(log(logEntry, treeEntry)));
        assertThat(later.get("results").get(0).get("status").asText()).isEqualTo("SYNCED");
        assertThat(later.get("results").get(0).get("replayed").asBoolean()).isFalse();
    }

    @Test
    void requestChecksAndPermissions() throws Exception {
        call(postJson(SYNC, Map.of("entries", List.of()))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(postJson(SYNC, Map.of("entries", List.of(entry(UUID.randomUUID(), "TRUCK", Map.of("a", 1))))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Another user's clientUuid is never replayed to someone else.
        UUID mine = UUID.randomUUID();
        sync(List.of(felledTree(mine, tree(null, "APPROVED"))));
        signInAs("FIELD_TEAM");
        JsonNode other = sync(List.of(felledTree(mine, tree(null, "APPROVED"))));
        assertThat(other.get("results").get(0).get("status").asText()).isEqualTo("CONFLICT");
        assertThat(other.get("results").get(0).has("resultId")).isFalse();   // null fields are left out

        signInAs("AUDITOR");
        call(postJson(SYNC, Map.of("entries", List.of(felledTree(UUID.randomUUID(), 1L))))).andExpect(status().isForbidden());
    }

    // ---- reference data -----------------------------------------------------------------------------------------

    @Test
    void referenceHasTheActivePermitItsOpenLotAndOnlyApprovedTrees() throws Exception {
        signInAs("COMPLIANCE");
        String licenceNo = "LIC-OC" + tag;
        call(postJson("/api/v1/licence-permit/licences", Map.of("licenceNumber", licenceNo, "licenceType", "TIMBER_DEALER",
                "issuingAuthority", "Forest Department", "issueDate", today.minusMonths(1).toString(),
                "expiryDate", today.plusMonths(6).toString()))).andExpect(status().isCreated());
        String permitNo = "FP-OC-" + tag;
        Map<String, Object> permit = new LinkedHashMap<>();
        permit.put("permitNo", permitNo);
        permit.put("licenceNo", licenceNo);
        permit.put("issuedBy", "Forest Department");
        permit.put("validFrom", today.toString());
        permit.put("validUntil", today.plusMonths(3).toString());
        permit.put("site", site);
        permit.put("lots", List.of("Lot 1"));
        permit.put("species", List.of("Mahogany " + tag));
        permit.put("quotaType", "VOLUME");
        permit.put("quotaM3", 40);
        permit.put("speciesQuotas", List.of());
        permit.put("draft", false);
        long permitId = body(call(postJson("/api/v1/licence-permit/felling-permits", permit)).andExpect(status().isCreated())).get("id").asLong();
        signInAs("COMPLIANCE");
        call(postJson("/api/v1/licence-permit/felling-permits/{id}/approve", Map.of(), permitId)).andExpect(status().isOk());

        long approved = tree(lotId, "APPROVED");
        long pending = tree(lotId, "PENDING_APPROVAL");

        signInAs("AUDITOR");   // READ is enough
        JsonNode ref = body(call(getJson(REFERENCE)).andExpect(status().isOk()));
        assertThat(ref.get("entryDeadlineDays").asInt()).isEqualTo(3);
        assertThat(ref.get("today").asText()).isEqualTo(today.toString());
        assertThat(ref.get("volumeSettings").get("formula").asText()).isEqualTo("SMALIAN");
        assertThat(ref.get("species").findValuesAsText("code")).contains("OC" + tag);

        JsonNode ourPermit = null;
        for (JsonNode p : ref.get("permits")) {
            if (p.get("id").asLong() == permitId) {
                ourPermit = p;
            }
        }
        assertThat(ourPermit).isNotNull();
        assertThat(ourPermit.get("permitNo").asText()).isEqualTo(permitNo);
        assertThat(ourPermit.get("lotIds").toString()).contains(String.valueOf(lotId));
        assertThat(ref.get("lots").findValuesAsText("id")).contains(String.valueOf(lotId));
        List<String> treeIds = ref.get("trees").findValuesAsText("id");
        assertThat(treeIds).contains(String.valueOf(approved)).doesNotContain(String.valueOf(pending));

        long siteId = ourPermit.get("siteId").asLong();
        JsonNode otherSite = body(call(getJson(REFERENCE + "?siteId={s}", siteId + 100000)).andExpect(status().isOk()));
        assertThat(otherSite.get("permits").findValuesAsText("id")).doesNotContain(String.valueOf(permitId));
        call(getJson(REFERENCE + "?siteId=abc")).andExpect(status().isBadRequest());
    }
}
