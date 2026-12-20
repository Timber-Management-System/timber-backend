package lk.timbertrack.transport.fr20_trips;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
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
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * FR-20 trips as the pages use them: form options, save (PLANNED, logs reserved), dispatch with the BR-04 checks
 * (IN_TRANSIT, delivery note, checkpoints) and the list.
 */
class TripPageIntegrationTest extends ApiTestBase {

    private String tag;
    private String site;
    private String fellingPermitNo;
    private long fellingPermitId;
    private List<String> logNos;
    private long vehicle;
    private long driver;
    private long expiredDriver;
    private String permitNo;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-20" + tag, today.minusYears(1), today.plusYears(1));
        site = "Ella " + tag;
        long siteId = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "S20-" + tag, site);
        long lot = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'L1') RETURNING id", Long.class, siteId);
        long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class,
                "S20" + tag, "Teak " + tag);
        fellingPermitNo = "FP-20" + tag;
        fellingPermitId = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, volume_method)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 20, 'HUBER') RETURNING id
                """, Long.class, fellingPermitNo, licence, siteId, today.minusDays(30), today.minusDays(30), today.plusDays(60));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 20)", fellingPermitId, species);
        jdbc.update("INSERT INTO licence.permit_lots (permit_id, lot_id) VALUES (?, ?)", fellingPermitId, lot);
        jdbc.update("INSERT INTO felling.teams (team_code, name) VALUES (?, ?)", "T20-" + tag, "Team " + tag);
        long tree = jdbc.queryForObject("""
                INSERT INTO site.trees (tag_no, lot_id, species_id, girth_cm, height_m, status) VALUES (?, ?, ?, 150, 20, 'APPROVED') RETURNING id
                """, Long.class, "T20-" + tag, lot, species);
        long person = createUser("FORESTRY_SUPERVISOR");
        jdbc.update("UPDATE auth.users SET full_name = ? WHERE id = ?", "Coordinator " + tag, person);
        signInAs("FIELD_TEAM");

        Map<String, Object> felled = new LinkedHashMap<>();
        felled.put("fellingDate", today.toString());
        felled.put("treeRecordId", String.valueOf(tree));
        felled.put("teamId", "T20-" + tag);
        felled.put("coordinator", "Coordinator " + tag);
        felled.put("actualLength", 12);
        felled.put("actualDiameter", 50);
        felled.put("logCount", 3);
        String felledId = body(call(postJson("/api/v1/felling/felled-trees", felled)).andExpect(status().isCreated())).get("id").asText();
        List<Map<String, Object>> pieces = List.of(Map.of("length", 4, "diameter", 54), Map.of("length", 4, "diameter", 50),
                Map.of("length", 4, "diameter", 46));
        JsonNode logs = body(call(postJson("/api/v1/felling/felled-trees/{id}/logs", Map.of("pieces", pieces), felledId))
                .andExpect(status().isCreated()));
        logNos = new ArrayList<>();
        logs.forEach(l -> logNos.add(l.get("logId").asText()));

        vehicle = jdbc.queryForObject("""
                INSERT INTO transport.vehicles (reg_no, capacity_m3, insurance_expires, revenue_lic_expires, status)
                VALUES (?, 12, ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "WP " + tag, today.plusYears(1), today.plusYears(1));
        driver = jdbc.queryForObject("""
                INSERT INTO transport.drivers (driver_code, full_name, licence_no, licence_expires, status)
                VALUES (?, ?, ?, ?, 'ON_DUTY') RETURNING id
                """, Long.class, "D20-" + tag, "Driver " + tag, "B" + tag, today.plusYears(2));
        expiredDriver = jdbc.queryForObject("""
                INSERT INTO transport.drivers (driver_code, full_name, licence_no, licence_expires, status)
                VALUES (?, ?, ?, ?, 'STANDBY') RETURNING id
                """, Long.class, "D21-" + tag, "Expired " + tag, "C" + tag, today.minusDays(1));
        permitNo = "TP-20" + tag;
        jdbc.update("""
                INSERT INTO licence.transport_permits (permit_no, felling_permit_id, valid_from, valid_to, max_logs, status)
                VALUES (?, ?, ?, ?, 10, 'ACTIVE')
                """, permitNo, fellingPermitId, today.minusDays(1), today.plusDays(10));
        signInAs("TRANSPORT");
    }

    private Map<String, Object> trip(long driverId, String permit, List<String> logs, boolean dispatch) {
        Map<String, Object> in = new LinkedHashMap<>();
        in.put("vehicleId", String.valueOf(vehicle));
        in.put("driverId", String.valueOf(driverId));
        in.put("departure", CompanyClock.today() + "T07:00");
        in.put("originSite", site);
        in.put("destinationMill", "Sawmill floor");
        in.put("permitRef", permit);
        in.put("logIds", logs);
        in.put("dispatch", dispatch);
        return in;
    }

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
