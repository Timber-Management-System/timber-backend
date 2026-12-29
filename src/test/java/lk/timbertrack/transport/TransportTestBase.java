package lk.timbertrack.transport;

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

/**
 * Data for the transport tests (FR-20 to FR-22): a felled tree with three tagged logs (FR-16, FR-17) under an ACTIVE
 * felling permit, a road-worthy vehicle, a driver (and one with an expired licence) and an ACTIVE transport permit.
 * Signed in as TRANSPORT.
 */
public abstract class TransportTestBase extends ApiTestBase {

    protected String tag;
    protected String site;
    protected String fellingPermitNo;
    protected long fellingPermitId;
    protected List<String> logNos;
    protected long vehicle;
    protected long driver;
    protected long expiredDriver;
    protected String permitNo;

    @BeforeEach
    void transportData() throws Exception {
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

    protected Map<String, Object> trip(long driverId, String permit, List<String> logs, boolean dispatch) {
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

}
