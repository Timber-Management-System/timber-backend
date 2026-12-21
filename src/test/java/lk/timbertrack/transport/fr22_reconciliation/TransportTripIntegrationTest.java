package lk.timbertrack.transport.fr22_reconciliation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import lk.timbertrack.transport.TransportTestBase;
import org.junit.jupiter.api.Test;

/**
 * FR-22 arrival and reconciliation as the page uses it: checkpoints on the road, arrival, scanning the logs in and
 * BR-11 (a missing log flags the trip; scanning it in and reconciling again matches it).
 */
class TransportTripIntegrationTest extends TransportTestBase {

    private static final String BASE = "/api/v1/transport/reconciliation/trips";

    @Test
    void aTripIsFollowedFromTheRoadToReconciliation() throws Exception {
        String tripId = body(call(postJson("/api/v1/transport/trips", trip(driver, permitNo, logNos, true))).andExpect(status().isCreated()))
                .get("id").asText();

        JsonNode trip = body(call(getJson(BASE + "/{id}", tripId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.permitRef").value(permitNo))
                .andExpect(jsonPath("$.routeLabel").value(site + " → Sawmill floor"))
                .andExpect(jsonPath("$.checkpoints.length()").value(4))
                .andExpect(jsonPath("$.checkpoints[0].kind").value("ORIGIN"))
                .andExpect(jsonPath("$.checkpoints[0].status").value("PASSED"))
                .andExpect(jsonPath("$.checkpoints[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.logs.length()").value(3))
                .andExpect(jsonPath("$.logs[0].received").value(false))
                .andExpect(jsonPath("$.reconciliation").doesNotExist())
                // BR-11 tolerance from the settings (2% by default), for the page's live check.
                .andExpect(jsonPath("$.volumeTolerancePct").value(2.0)));
        String checkpoint = trip.get("checkpoints").get(1).get("id").asText();

        call(postJson(BASE + "/{id}/checkpoints/{cp}/pass", Map.of("officerName", "Officer Bandara", "gpsCoords", "7.29, 80.63"), tripId,
                checkpoint)).andExpect(status().isOk())
                .andExpect(jsonPath("$.checkpoints[1].status").value("PASSED"))
                .andExpect(jsonPath("$.checkpoints[1].officerName").value("Officer Bandara"))
                .andExpect(jsonPath("$.checkpoints[2].status").value("ACTIVE"));
        call(postJson(BASE + "/{id}/checkpoints/{cp}/pass", Map.of("officerName", "Officer Bandara"), tripId, checkpoint))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CHECKPOINT_PASSED"));

        // Logs are scanned in at the sawmill, after arrival.
        call(patchJson(BASE + "/{id}/logs/{log}", Map.of("received", true), tripId, logNos.get(0)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_ARRIVED"));

        call(postJson(BASE + "/{id}/arrive", Map.of("sawmillReceiver", "K. Perera", "odometerKm", "48211", "arrivalNote", "Gate 2"), tripId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARRIVED_PENDING"))
                .andExpect(jsonPath("$.sawmillReceiver").value("K. Perera"))
                .andExpect(jsonPath("$.odometerKm").value(48211))
                .andExpect(jsonPath("$.arrivedAt").exists())
                .andExpect(jsonPath("$.checkpoints[3].status").value("PASSED"))
                .andExpect(jsonPath("$.checkpoints[3].note").value("Gate 2"))
                .andExpect(jsonPath("$.logs[2].received").value(true))
                .andExpect(jsonPath("$.logs[2].scannedBy").value("K. Perera"));
        call(postJson(BASE + "/{id}/arrive", Map.of("sawmillReceiver", "K. Perera"), tripId))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_IN_TRANSIT"));

        // One log did not come: BR-11 flags the trip.
        call(patchJson(BASE + "/{id}/logs/{log}", Map.of("received", false), tripId, logNos.get(2))).andExpect(status().isOk())
                .andExpect(jsonPath("$.logs[2].received").value(false));
        call(postJson(BASE + "/{id}/reconcile", Map.of("submittedBy", "Clerk Silva", "investigationNote", "Log not on the truck"), tripId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISCREPANCY_FLAGGED"))
                .andExpect(jsonPath("$.reconciliation.status").value("FLAGGED"))
                .andExpect(jsonPath("$.reconciliation.submittedBy").value("Clerk Silva"))
                .andExpect(jsonPath("$.reconciliation.investigationCategory").value("MISSING_IN_TRANSIT"))
                .andExpect(jsonPath("$.reconciliation.missingLogIds[0]").value(logNos.get(2)))
                .andExpect(jsonPath("$.reconciliation.loadedCount").value(3))
                .andExpect(jsonPath("$.reconciliation.receivedCount").value(2))
                .andExpect(jsonPath("$.reconciliation.varianceCount").value(1))
                .andExpect(jsonPath("$.reconciliation.loadedVolumeM3").value(2.366))
                .andExpect(jsonPath("$.reconciliation.receivedVolumeM3").value(1.701))
                .andExpect(jsonPath("$.reconciliation.varianceVolumeM3").value(0.665));
        assertThat(jdbc.queryForObject("SELECT status FROM transport.trips WHERE id = ?", String.class, Long.valueOf(tripId)))
                .isEqualTo("DISCREPANCY");

        // The log turns up under the load: scanned in, reconciled again, matched.
        call(patchJson(BASE + "/{id}/logs/{log}", Map.of(), tripId, logNos.get(2))).andExpect(status().isOk())
                .andExpect(jsonPath("$.logs[2].received").value(true));
        call(postJson(BASE + "/{id}/reconcile", Map.of("submittedBy", "Clerk Silva"), tripId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECONCILED_MATCHED"))
                .andExpect(jsonPath("$.reconciliation.status").value("MATCHED"))
                .andExpect(jsonPath("$.reconciliation.missingLogIds.length()").value(0));
        assertThat(jdbc.queryForObject("SELECT status FROM transport.trips WHERE id = ?", String.class, Long.valueOf(tripId)))
                .isEqualTo("DELIVERED");
        call(patchJson(BASE + "/{id}/logs/{log}", Map.of("received", false), tripId, logNos.get(0)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_RECONCILED"));

        // The record behind it, on the records endpoint.
        call(getJson("/api/v1/transport/reconciliation/records?tripId={id}", tripId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].status").value("MATCHED"));

        call(getJson(BASE + "?q={q}", "WP " + tag)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(tripId));
    }
}
