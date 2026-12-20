package lk.timbertrack.transport.fr22_reconciliation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class ReconciliationApiTest extends ApiTestBase {

    private static final String BASE = "/api/v1/transport/reconciliation/records";

    private long createTrip(String status, BigDecimal loadedM3) {
        String key = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return jdbc.queryForObject("""
                INSERT INTO transport.trips (trip_no, destination, loaded_m3, status)
                VALUES (?, 'Central Sawmill', ?, ?) RETURNING id
                """, Long.class, "TRP-" + key, loadedM3, status);
    }

    private void addTripLog(long tripId, BigDecimal volumeM3, boolean received) {
        jdbc.update("""
                INSERT INTO transport.trip_logs (trip_id, volume_m3, received)
                VALUES (?, ?, ?)
                """, tripId, volumeM3, received);
    }

    private Map<String, Object> reconciliationPayload(long tripId, BigDecimal expectedM3, BigDecimal receivedM3) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tripId", tripId);
        if (expectedM3 != null) {
            m.put("expectedM3", expectedM3);
        }
        if (receivedM3 != null) {
            m.put("receivedM3", receivedM3);
        }
        return m;
    }

    @Test
    void createMatchedWithinToleranceAndDefaultsFromTrip() throws Exception {
        signInAs("TRANSPORT");
        long tripId = createTrip("DELIVERED", new BigDecimal("10.000"));
        addTripLog(tripId, new BigDecimal("5.000"), true);
        addTripLog(tripId, new BigDecimal("4.850"), true);

        // expectedM3 defaults from trip.loadedM3; log counts default from transport.trip_logs.
        // 10.000 vs 9.850 -> 1.50% <= 2.00% default tolerance -> MATCHED.
        JsonNode created = body(call(postJson(BASE, reconciliationPayload(tripId, null, new BigDecimal("9.850"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripId").value(tripId))
                .andExpect(jsonPath("$.expectedM3").value(10.0))
                .andExpect(jsonPath("$.receivedM3").value(9.85))
                .andExpect(jsonPath("$.differenceM3").value(-0.15))
                .andExpect(jsonPath("$.differencePct").value(1.5))
                .andExpect(jsonPath("$.loadedLogs").value(2))
                .andExpect(jsonPath("$.receivedLogs").value(2))
                .andExpect(jsonPath("$.missingLogs").value(0))
                .andExpect(jsonPath("$.status").value("MATCHED"))
                .andExpect(jsonPath("$.tripStatus").value("RECONCILED_MATCHED"))
                .andExpect(jsonPath("$.version").value(0)));

        long id = created.get("id").asLong();

        call(getJson(BASE + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("MATCHED"))
                .andExpect(jsonPath("$.tripStatus").value("RECONCILED_MATCHED"));

        // MATCHED reconciliations cannot be edited or approved.
        call(putJson(BASE + "/{id}", Map.of("receivedM3", new BigDecimal("9.900"), "version", 0), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        signInAs("ADMIN");
        call(postJson(BASE + "/{id}/approve", Map.of("version", 0, "reason", "Attempt on matched"), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
    }

    @Test
    void flaggedVarianceUpdateMakerCheckerAndApproveWorkflow() throws Exception {
        long makerId = signInAs("ADMIN");
        long tripId = createTrip("DISCREPANCY", new BigDecimal("20.000"));

        Map<String, Object> payload = reconciliationPayload(tripId, new BigDecimal("20.000"), new BigDecimal("18.500"));
        payload.put("loadedLogs", 10);
        payload.put("receivedLogs", 9);
        payload.put("investigationCategory", "MISSING_IN_TRANSIT");
        payload.put("investigationNote", "One teak log missing at yard scan");

        // 7.50% variance > 2.00% -> FLAGGED variance case opened.
        JsonNode flagged = body(call(postJson(BASE, payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FLAGGED"))
                .andExpect(jsonPath("$.tripStatus").value("DISCREPANCY_FLAGGED"))
                .andExpect(jsonPath("$.differenceM3").value(-1.5))
                .andExpect(jsonPath("$.differencePct").value(7.5))
                .andExpect(jsonPath("$.loadedLogs").value(10))
                .andExpect(jsonPath("$.receivedLogs").value(9))
                .andExpect(jsonPath("$.missingLogs").value(1))
                .andExpect(jsonPath("$.investigationCategory").value("MISSING_IN_TRANSIT"))
                .andExpect(jsonPath("$.version").value(0)));

        long id = flagged.get("id").asLong();

        // Partial update while FLAGGED works and increments version.
        JsonNode updated = body(call(putJson(BASE + "/{id}", Map.of(
                        "investigationNote", "Verified weighbridge slip; log fell at loading bay",
                        "version", 0), id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FLAGGED"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.investigationNote").value("Verified weighbridge slip; log fell at loading bay")));
        assertThat(updated.get("version").asLong()).isEqualTo(1L);

        // Stale version on PUT -> 409 VERSION_CONFLICT.
        call(putJson(BASE + "/{id}", Map.of("investigationNote", "Stale write", "version", 0), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // Stale version on approve -> 409 VERSION_CONFLICT.
        call(postJson(BASE + "/{id}/approve", Map.of("version", 0, "reason", "Stale approve"), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // Approve without reason -> 400 VALIDATION_FAILED.
        call(postJson(BASE + "/{id}/approve", Map.of("version", 1, "reason", "   "), id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // BR-07 maker-checker: creator cannot approve own flagged reconciliation.
        signInAsUser(makerId);
        call(postJson(BASE + "/{id}/approve", Map.of("version", 1, "reason", "Self approval attempt"), id))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // Different approver approves -> APPROVED.
        long checkerId = signInAs("ADMIN");
        JsonNode approved = body(call(postJson(BASE + "/{id}/approve", Map.of(
                        "version", 1,
                        "reason", "Accepted after depot count verification"), id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.tripStatus").value("RECONCILED_MATCHED"))
                .andExpect(jsonPath("$.approvedBy").value(checkerId))
                .andExpect(jsonPath("$.approvedAt").exists())
                .andExpect(jsonPath("$.reason").value("Accepted after depot count verification"))
                .andExpect(jsonPath("$.version").value(2)));
        assertThat(approved.get("approvedBy").asLong()).isEqualTo(checkerId);

        // Once APPROVED, edits and re-approvals are blocked (409 INVALID_STATUS).
        call(putJson(BASE + "/{id}", Map.of("investigationNote", "Late edit", "version", 2), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        call(postJson(BASE + "/{id}/approve", Map.of("version", 2, "reason", "Double approve"), id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
    }

    @Test
    void validationErrorsPermissionsAndInvalidTripStatus() throws Exception {
        signInAs("TRANSPORT");

        // Missing required fields -> 400 VALIDATION_FAILED with fieldErrors.
        call(postJson(BASE, Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").exists());

        // Invalid investigationCategory -> 400 VALIDATION_FAILED with fieldErrors.
        long deliveredTrip = createTrip("DELIVERED", new BigDecimal("10.000"));
        Map<String, Object> badCategory = reconciliationPayload(deliveredTrip, new BigDecimal("10.000"), new BigDecimal("9.000"));
        badCategory.put("investigationCategory", "INVALID_CATEGORY");
        call(postJson(BASE, badCategory))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("investigationCategory"));

        // receivedLogs > loadedLogs -> 400 VALIDATION_FAILED.
        Map<String, Object> badCounts = reconciliationPayload(deliveredTrip, new BigDecimal("10.000"), new BigDecimal("9.900"));
        badCounts.put("loadedLogs", 5);
        badCounts.put("receivedLogs", 6);
        call(postJson(BASE, badCounts))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // PLANNED or CANCELLED trips cannot be reconciled -> 409 INVALID_STATUS.
        long plannedTrip = createTrip("PLANNED", new BigDecimal("10.000"));
        call(postJson(BASE, reconciliationPayload(plannedTrip, new BigDecimal("10.000"), new BigDecimal("10.000"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        long cancelledTrip = createTrip("CANCELLED", new BigDecimal("10.000"));
        call(postJson(BASE, reconciliationPayload(cancelledTrip, new BigDecimal("10.000"), new BigDecimal("10.000"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // Non-existent trip -> 404 NOT_FOUND.
        call(postJson(BASE, reconciliationPayload(999_999_999L, new BigDecimal("10.000"), new BigDecimal("10.000"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        // Create a flagged reconciliation as TRANSPORT, then check approve permission (403 FORBIDDEN).
        Map<String, Object> flaggedReq = reconciliationPayload(deliveredTrip, new BigDecimal("10.000"), new BigDecimal("9.000"));
        JsonNode created = body(call(postJson(BASE, flaggedReq)).andExpect(status().isCreated()));
        long id = created.get("id").asLong();

        call(postJson(BASE + "/{id}/approve", Map.of("version", 0, "reason", "No approve permission"), id))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // AUDITOR is read-only -> 200 on GET, 403 FORBIDDEN on POST/PUT/approve.
        signInAs("AUDITOR");
        call(getJson(BASE + "/{id}", id)).andExpect(status().isOk());
        call(postJson(BASE, reconciliationPayload(deliveredTrip, new BigDecimal("10.000"), new BigDecimal("10.000"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        call(putJson(BASE + "/{id}", Map.of("investigationNote", "Blocked", "version", 0), id))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        call(postJson(BASE + "/{id}/approve", Map.of("version", 0, "reason", "Blocked"), id))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // BR-09: DELETE is never allowed.
        call(delete(BASE + "/{id}", id))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("DELETE_NOT_ALLOWED"));
    }

    @Test
    void listSupportsFilteringSearchAndPaging() throws Exception {
        signInAs("TRANSPORT");
        String tag = UUID.randomUUID().toString().substring(0, 8);
        long tripMatched = createTrip("DELIVERED", new BigDecimal("12.000"));
        long tripFlagged1 = createTrip("DISCREPANCY", new BigDecimal("12.000"));
        long tripFlagged2 = createTrip("DISCREPANCY", new BigDecimal("12.000"));

        call(postJson(BASE, Map.of(
                        "tripId", tripMatched,
                        "expectedM3", new BigDecimal("12.000"),
                        "receivedM3", new BigDecimal("11.900"),
                        "investigationNote", "Match-" + tag)))
                .andExpect(status().isCreated());

        call(postJson(BASE, Map.of(
                        "tripId", tripFlagged1,
                        "expectedM3", new BigDecimal("12.000"),
                        "receivedM3", new BigDecimal("11.000"),
                        "investigationCategory", "QR_DAMAGED",
                        "investigationNote", "Flag-" + tag)))
                .andExpect(status().isCreated());

        call(postJson(BASE, Map.of(
                        "tripId", tripFlagged2,
                        "expectedM3", new BigDecimal("12.000"),
                        "receivedM3", new BigDecimal("10.500"),
                        "investigationCategory", "QR_DAMAGED",
                        "investigationNote", "Flag-" + tag)))
                .andExpect(status().isCreated());

        // Filter by status + q search + paging
        call(getJson(BASE + "?status=FLAGGED&q={q}&page=1&pageSize=1&sort=id,desc", "Flag-" + tag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(1))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].status").value("FLAGGED"))
                .andExpect(jsonPath("$.items[0].investigationCategory").value("QR_DAMAGED"));

        // Filter by tripId
        call(getJson(BASE + "?tripId={tripId}", tripMatched))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].tripId").value(tripMatched))
                .andExpect(jsonPath("$.items[0].status").value("MATCHED"));
    }
}
