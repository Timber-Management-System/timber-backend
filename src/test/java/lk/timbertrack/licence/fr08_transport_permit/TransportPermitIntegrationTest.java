package lk.timbertrack.licence.fr08_transport_permit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr08_transport_permit.service.TransportPermitService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TransportPermitIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/licence-permit/transport-permits";

    @Autowired
    TransportPermitService transportPermits;

    private String tag;
    private String parentNo;
    private LocalDate parentEnds;
    private final List<String> logs = new ArrayList<>();

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        parentEnds = today.plusDays(40);
        Long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-T" + tag, today.minusYears(1), today.plusYears(1));
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "T-" + tag, "Galle " + tag);
        Long teak = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "TT" + tag, "Teak " + tag);
        parentNo = "FP-T" + tag;
        Long permit = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 80, 'SMALIAN') RETURNING id
                """, Long.class, parentNo, licence, site, today.minusDays(10), today.minusDays(10), parentEnds);
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 80)", permit, teak);
        Long workOrder = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, permit_id) VALUES (?, ?) RETURNING id", Long.class,
                "WO-T" + tag, permit);
        Long tree = jdbc.queryForObject("INSERT INTO felling.felled_trees (work_order_id, permit_id) VALUES (?, ?) RETURNING id", Long.class,
                workOrder, permit);
        logs.clear();
        for (int i = 1; i <= 3; i++) {
            String logNo = "LOG-" + tag + "-" + i;
            jdbc.update("INSERT INTO felling.logs (log_no, felled_tree_id, species_id, length_m, small_end_cm, volume_m3) VALUES (?, ?, ?, 4.2, 48, 2.4)",
                    logNo, tree, teak);
            logs.add(logNo);
        }
    }

    private Map<String, Object> permit(String no, List<String> logIds, boolean draft) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitId", no);
        m.put("scope", "PER_TRIP");
        m.put("tripOrConsignmentRef", "TRIP-" + tag);
        m.put("deliveryNoteRef", "DN-" + tag);
        m.put("parentFellingPermit", parentNo);
        m.put("vehicleAndRoute", "WP LB-4521 · Galle to Colombo yard");
        m.put("driverName", "Saman Kumara");
        m.put("volumeM3", 4.8);
        m.put("selectedLogIds", logIds);
        m.put("expiryDate", CompanyClock.today().plusDays(3).toString());
        m.put("issueImmediately", false);
        m.put("draft", draft);
        return m;
    }

    @Test
    void recordApproveDispatchAdjust() throws Exception {
        long maker = signInAs("COMPLIANCE");
        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("parentPermits").findValuesAsText("value")).contains(parentNo);
        assertThat(options.get("logs").findValuesAsText("logId")).containsAll(logs);

        String no = "TP-" + tag;
        JsonNode draft = body(call(postJson(BASE, permit(no, logs.subList(0, 2), true))).andExpect(status().isCreated()));
        String id = draft.get("id").asText();
        assertThat(draft.get("status").asText()).isEqualTo("DRAFT");
        assertThat(draft.get("qrLogCount").asInt()).isEqualTo(2);
        assertThat(draft.get("traceableLogsSummary").asText()).contains(logs.get(0) + " to " + logs.get(1)).contains("Smalian");
        call(postJson(BASE, permit(no.toLowerCase(), List.of(), true)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PERMIT_ID_EXISTS"));

        Map<String, Object> tooLong = permit(no, logs.subList(0, 2), false);
        tooLong.put("expiryDate", parentEnds.plusDays(1).toString());
        call(putJson(BASE + "/{id}", tooLong, id)).andExpect(status().isBadRequest());
        JsonNode pending = body(call(putJson(BASE + "/{id}", permit(no, logs.subList(0, 2), false), id)).andExpect(status().isOk()));
        assertThat(pending.get("status").asText()).isEqualTo("PENDING");

        // A log on an open permit can't go on a second one (BR-03).
        call(postJson(BASE, permit("TP2-" + tag, List.of(logs.get(1)), false)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("LOG_NOT_AVAILABLE"));
        JsonNode left = body(call(getJson(BASE + "/form-options")));
        assertThat(left.get("logs").findValuesAsText("logId")).contains(logs.get(2)).doesNotContain(logs.get(0), logs.get(1));

        call(postJson(BASE + "/{id}/approve", Map.of(), id))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
        long checker = signInAs("COMPLIANCE");
        assertThat(checker).isNotEqualTo(maker);
        JsonNode active = body(call(postJson(BASE + "/{id}/approve", Map.of("reason", "Quota verified"), id)).andExpect(status().isOk()));
        assertThat(active.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(active.get("expiresInHours").asLong()).isPositive();
        call(putJson(BASE + "/{id}", permit(no, logs.subList(0, 2), false), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        signInAs("TRANSPORT");
        JsonNode moving = body(call(postJson(BASE + "/{id}/dispatch", null, id)).andExpect(status().isOk()));
        assertThat(moving.get("status").asText()).isEqualTo("IN_TRANSIT");
        assertThat(moving.get("completedTripsCount").asInt()).isEqualTo(1);
        call(postJson(BASE + "/{id}/dispatch", null, id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_DISPATCHABLE"));

        signInAs("COMPLIANCE");
        call(postJson(BASE + "/{id}/adjustments", Map.of("reason", "short"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode adjusted = body(call(postJson(BASE + "/{id}/adjustments", Map.of("reason", "Weighbridge reading at the yard", "volumeM3", 4.6), id))
                .andExpect(status().isOk()));
        assertThat(adjusted.get("volumeM3").decimalValue()).isEqualByComparingTo("4.6");
        JsonNode trail = adjusted.get("auditTrail");
        assertThat(trail.size()).isEqualTo(5); // created, updated, approved, dispatched, adjusted
        assertThat(trail.get(4).get("action").asText()).contains("4.800 m³ to 4.600 m³");
        assertThat(trail.get(4).get("reason").asText()).isEqualTo("Weighbridge reading at the yard");
    }

    @Test
    void issueImmediatelyNeedsApproveAndLapsedPermitsExpire() throws Exception {
        signInAs("FOREST_OFFICER");
        Map<String, Object> issue = permit("TPI-" + tag, List.of(), false);
        issue.put("issueImmediately", true);
        call(postJson(BASE, issue)).andExpect(status().isForbidden());

        signInAs("COMPLIANCE");
        JsonNode issued = body(call(postJson(BASE, issue)).andExpect(status().isCreated()));
        assertThat(issued.get("status").asText()).isEqualTo("ACTIVE");

        jdbc.update("UPDATE licence.transport_permits SET valid_from = ?, valid_to = ? WHERE id = ?", CompanyClock.today().minusDays(3), CompanyClock.today().minusDays(1),
                Long.valueOf(issued.get("id").asText()));
        assertThat(transportPermits.expireLapsed()).isGreaterThanOrEqualTo(1);
        JsonNode expired = body(call(getJson(BASE + "/{id}", issued.get("id").asText())));
        assertThat(expired.get("status").asText()).isEqualTo("EXPIRED");
        assertThat(expired.get("expiresInHours").asLong()).isZero();

        JsonNode list = body(call(getJson(BASE + "?parent={p}", parentNo)).andExpect(status().isOk()));
        assertThat(list.get("totalItems").asLong()).isEqualTo(1);
    }
}
