package lk.timbertrack.transport.fr20_trips;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.transport.TransportTestBase;
import org.junit.jupiter.api.Test;

/**
 * FR-20 trips as the pages use them: form options, save (PLANNED, logs reserved), dispatch with the BR-04 checks
 * (IN_TRANSIT, delivery note, checkpoints) and the list.
 */
class TripPageIntegrationTest extends TransportTestBase {

    @Test
    void formOptionsListTheVehiclesDriversAndFreeLogs() throws Exception {
        call(getJson("/api/v1/transport/trips/form-options")).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicles[?(@.regNo == 'WP " + tag + "')].serviceUpToDate").value(hasItem(true)))
                .andExpect(jsonPath("$.drivers[?(@.fullName == 'Expired " + tag + "')].licenceExpiry")
                        .value(hasItem(CompanyClock.today().minusDays(1).toString())))
                .andExpect(jsonPath("$.origins").value(hasItem(site)))
                .andExpect(jsonPath("$.destinations").value(hasItem("Sawmill floor")))
                .andExpect(jsonPath("$.availableLogs[?(@.logId == '" + logNos.get(0) + "')].fellingPermitRef").value(hasItem(fellingPermitNo)))
                .andExpect(jsonPath("$.availableLogs[?(@.logId == '" + logNos.get(0) + "')].fellingPermitValid").value(hasItem(true)))
                .andExpect(jsonPath("$.nextTripCode").value(startsWith("TRP-")))
                .andExpect(jsonPath("$.nextDeliveryNoteNo").value(startsWith("DN-")));
    }

    @Test
    void formOptionsShowTheCapacityEnteredOnTheFleetPage() throws Exception {
        jdbc.update("UPDATE transport.vehicles SET capacity_tons = 15, capacity_m3 = NULL WHERE reg_no = ?", "WP " + tag);
        call(getJson("/api/v1/transport/trips/form-options")).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicles[?(@.regNo == 'WP " + tag + "')].capacityTons").value(hasItem(15.0)));
    }

    @Test
    void saveReservesTheLogsAndDispatchSendsTheTripOnItsWay() throws Exception {
        JsonNode planned = body(call(postJson("/api/v1/transport/trips", trip(driver, "", logNos.subList(0, 2), false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripCode").value(startsWith("TRP-")))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.vehicleNo").value("WP " + tag))
                .andExpect(jsonPath("$.driverName").value("Driver " + tag))
                .andExpect(jsonPath("$.originSite").value(site))
                .andExpect(jsonPath("$.logs.length()").value(2))
                .andExpect(jsonPath("$.logs[0].treeId").value("T20-" + tag))
                .andExpect(jsonPath("$.deliveryNoteNo").doesNotExist()));
        String plannedId = planned.get("id").asText();

        // A reserved log cannot go on another trip, and is no longer offered.
        call(postJson("/api/v1/transport/trips", trip(driver, permitNo, List.of(logNos.get(0)), true)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOG_UNAVAILABLE"))
                .andExpect(jsonPath("$.details.logIds[0]").value(logNos.get(0)));
        JsonNode options = body(call(getJson("/api/v1/transport/trips/form-options")));
        List<String> free = new ArrayList<>();
        options.get("availableLogs").forEach(l -> free.add(l.get("logId").asText()));
        assertThat(free).contains(logNos.get(2)).doesNotContain(logNos.get(0), logNos.get(1));

        // The saved trip has no permit: dispatching it fails the permit check.
        call(postJson("/api/v1/transport/trips/{id}/depart", Map.of(), plannedId)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISPATCH_CHECKS_FAILED"))
                .andExpect(jsonPath("$.details.failed[0]").value("permit"));

        // Dispatch the third log straight from the form.
        call(postJson("/api/v1/transport/trips", trip(driver, permitNo, List.of(logNos.get(2)), true))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.permitRef").value(permitNo))
                .andExpect(jsonPath("$.deliveryNoteNo").value(startsWith("DN-")))
                .andExpect(jsonPath("$.volumeM3").value(0.665));
        assertThat(jdbc.queryForObject("SELECT status FROM felling.logs WHERE log_no = ?", String.class, logNos.get(2))).isEqualTo("IN_TRANSIT");
        assertThat(jdbc.queryForObject("SELECT status FROM licence.transport_permits WHERE permit_no = ?", String.class, permitNo))
                .isEqualTo("IN_TRANSIT");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM transport.trip_checkpoints c JOIN transport.trips t ON t.id = c.trip_id
                  JOIN transport.trip_logs tl ON tl.trip_id = t.id JOIN felling.logs l ON l.id = tl.log_id WHERE l.log_no = ?
                """, Integer.class, logNos.get(2))).isEqualTo(4);

        call(getJson("/api/v1/transport/trips?q={q}", "WP " + tag)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[*].status").value(org.hamcrest.Matchers.containsInAnyOrder("PLANNED", "IN_TRANSIT")));
    }

    /** FR-21: the delivery note made on dispatch, read by its number. */
    @Test
    void dispatchMakesTheDeliveryNote() throws Exception {
        String noteNo = body(call(postJson("/api/v1/transport/trips", trip(driver, permitNo, logNos, true))).andExpect(status().isCreated()))
                .get("deliveryNoteNo").asText();
        call(getJson("/api/v1/transport/delivery-notes/{no}", noteNo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.noteNo").value(noteNo))
                .andExpect(jsonPath("$.tripCode").value(startsWith("TRP-")))
                .andExpect(jsonPath("$.issuedDate").value(CompanyClock.today().toString()))
                .andExpect(jsonPath("$.permitRef").value(permitNo))
                .andExpect(jsonPath("$.vehicleNo").value("WP " + tag))
                .andExpect(jsonPath("$.driverName").value("Driver " + tag))
                .andExpect(jsonPath("$.originSite").value(site))
                .andExpect(jsonPath("$.destinationMill").value("Sawmill floor"))
                .andExpect(jsonPath("$.fellingPermits[0]").value(fellingPermitNo))
                .andExpect(jsonPath("$.lines.length()").value(3))
                .andExpect(jsonPath("$.lines[0].position").value(1))
                .andExpect(jsonPath("$.lines[0].logId").value(logNos.get(0)))
                .andExpect(jsonPath("$.lines[0].treeId").value("T20-" + tag))
                .andExpect(jsonPath("$.totalLogs").value(3))
                // 0.916 + 0.785 + 0.665
                .andExpect(jsonPath("$.totalVolumeM3").value(2.366));
        var pdf = call(getJson("/api/v1/transport/delivery-notes/{no}/pdf", noteNo)).andExpect(status().isOk()).andReturn();
        assertThat(new String(pdf.getResponse().getContentAsByteArray(), 0, 4)).isEqualTo("%PDF");
        call(getJson("/api/v1/transport/delivery-notes?q={q}", noteNo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].noteNo").value(noteNo));
        call(getJson("/api/v1/transport/delivery-notes/{no}", "DN-NOPE")).andExpect(status().isNotFound());
    }

    @Test
    void dispatchChecksAreRepeatedOnTheServer() throws Exception {
        // Expired licence and a felling permit that has lapsed.
        jdbc.update("UPDATE licence.felling_permits SET status = 'EXPIRED' WHERE id = ?", fellingPermitId);
        call(postJson("/api/v1/transport/trips", trip(expiredDriver, permitNo, logNos, true))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISPATCH_CHECKS_FAILED"))
                .andExpect(jsonPath("$.details.failed").value(org.hamcrest.Matchers.containsInAnyOrder("licence", "logs")));
        // Nothing was saved: the logs are still free.
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM transport.trip_logs tl JOIN felling.logs l ON l.id = tl.log_id WHERE l.log_no = ?
                """, Integer.class, logNos.get(0))).isZero();

        call(postJson("/api/v1/transport/trips", trip(driver, "TP-NOPE", logNos, false))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERMIT_NOT_FOUND"));
        Map<String, Object> unknown = trip(driver, "", logNos, false);
        unknown.put("vehicleId", "999999999");
        call(postJson("/api/v1/transport/trips", unknown)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VEHICLE_OR_DRIVER_NOT_FOUND"));
    }
}
