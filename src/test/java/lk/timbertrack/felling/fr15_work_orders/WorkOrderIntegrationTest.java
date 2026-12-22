package lk.timbertrack.felling.fr15_work_orders;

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

class WorkOrderIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/felling/work-orders";
    private static final String TEAMS = "/api/v1/felling/teams";

    private String tag;
    private String site;
    private String teamCode;
    private String coordinator;
    private String permitNo;
    private long permitId;
    private long lotId;
    private long bareLotId;
    private long alternativeLotId;
    private long speciesId;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        site = "Kegalle Block " + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false)", "TK" + tag, "Teak " + tag);
        speciesId = jdbc.queryForObject("SELECT id FROM admin.species WHERE code = ?", Long.class, "TK" + tag);

        long supervisorId = signInAs("FORESTRY_SUPERVISOR");
        coordinator = jdbc.queryForObject("SELECT full_name FROM auth.users WHERE id = ?", String.class, supervisorId);
        lotId = lot("Lot 4");
        bareLotId = lot("Lot 6");
        alternativeLotId = lot("Lot 8");

        // A team led by the supervisor (APPROVE on TREES_FELLING).
        teamCode = "TEAM-" + tag;
        Map<String, Object> team = Map.of("code", teamCode, "name", "Felling team " + tag, "leader", coordinator, "members", 6);
        call(postJson(TEAMS, team)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(teamCode))
                .andExpect(jsonPath("$.leader").value(coordinator)).andExpect(jsonPath("$.members").value(6));
        call(postJson(TEAMS, team)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_TEAM"));

        // An ACTIVE felling permit on Lots 4 and 8 (FR-04, FR-05; maker and checker are different people).
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        String licenceNo = "LIC-WO" + tag;
        call(postJson("/api/v1/licence-permit/licences", Map.of("licenceNumber", licenceNo, "licenceType", "TIMBER_DEALER",
                "issuingAuthority", "Forest Department", "issueDate", today.minusMonths(1).toString(),
                "expiryDate", today.plusMonths(6).toString()))).andExpect(status().isCreated());
        permitNo = "FP-WO-" + tag;
        Map<String, Object> permit = new LinkedHashMap<>();
        permit.put("permitNo", permitNo);
        permit.put("licenceNo", licenceNo);
        permit.put("issuedBy", "Forest Department");
        permit.put("validFrom", today.toString());
        permit.put("validUntil", today.plusMonths(3).toString());
        permit.put("site", site);
        permit.put("lots", List.of("Lot 4", "Lot 8"));
        permit.put("species", List.of("Teak " + tag));
        permit.put("quotaType", "VOLUME");
        permit.put("quotaM3", 50);
        permit.put("speciesQuotas", List.of());
        permit.put("draft", false);
        permitId = body(call(postJson("/api/v1/licence-permit/felling-permits", permit)).andExpect(status().isCreated())).get("id").asLong();
        signInAs("COMPLIANCE");
        call(postJson("/api/v1/licence-permit/felling-permits/{id}/approve", Map.of(), permitId)).andExpect(status().isOk());
        signInAs("FORESTRY_SUPERVISOR");
    }

    private long lot(String lotNo) throws Exception {
        Map<String, Object> lot = new LinkedHashMap<>();
        lot.put("siteName", site);
        lot.put("lotNumber", lotNo);
        lot.put("district", "Kegalle");
        lot.put("owner", "State forest");
        lot.put("ownershipType", "STATE");
        lot.put("area", 8);
        lot.put("latitude", 7.0447);
        lot.put("longitude", 80.2551);
        return body(call(postJson("/api/v1/site-tree/site-lots", lot)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> order(LocalDate date, long lot, int target, List<String> equipment) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("scheduledDate", date.toString());
        m.put("siteLotId", lot);
        m.put("teamId", teamCode);
        m.put("coordinator", coordinator);
        m.put("equipment", equipment);
        m.put("targetTrees", target);
        m.put("notes", "Confirm the access road the day before.");
        return m;
    }

    private long tree(long lot, String status) {
        return jdbc.queryForObject("INSERT INTO site.trees (tag_no, lot_id, species_id, status) VALUES (?, ?, ?, ?) RETURNING id", Long.class,
                "TREE-WO-" + UUID.randomUUID().toString().substring(0, 8), lot, speciesId, status);
    }

    @Test
    void planStartAddTreesAndComplete() throws Exception {
        LocalDate today = CompanyClock.today();
        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("teams").findValuesAsText("id")).contains(teamCode);
        assertThat(options.get("coordinators").toString()).contains(coordinator);
        assertThat(options.get("equipment").toString()).contains("Chainsaw");
        for (JsonNode lot : options.get("lots")) {
            if (lot.get("id").asText().equals(String.valueOf(lotId))) {
                assertThat(lot.get("permitId").asText()).isEqualTo(permitNo);
                assertThat(lot.get("ready").asBoolean()).isTrue();
            }
            if (lot.get("id").asText().equals(String.valueOf(bareLotId))) {
                assertThat(lot.get("ready").asBoolean()).isFalse();
            }
        }
        assertThat(body(call(getJson("/api/v1/felling/coordinators")).andExpect(status().isOk())).toString()).contains(coordinator);

        // Checks on the form.
        call(postJson(BASE, order(today.minusDays(1), lotId, 3, List.of("Chainsaw")))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details.field").value("scheduledDate"));
        call(postJson(BASE, order(today.plusDays(2), lotId, 3, List.of("Chainsaw", "Hovercraft")))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details.field").value("equipment"));
        call(postJson(BASE, order(today.plusDays(2), bareLotId, 3, List.of("Chainsaw")))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NO_PERMIT"));
        call(postJson(BASE, order(today.plusDays(2), lotId, 0, List.of("Chainsaw")))).andExpect(status().isBadRequest());
        Map<String, Object> badTeam = order(today.plusDays(2), lotId, 3, List.of("Chainsaw"));
        badTeam.put("teamId", "NO-SUCH-TEAM");
        call(postJson(BASE, badTeam)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("UNKNOWN_TEAM"));
        Map<String, Object> badCoordinator = order(today.plusDays(2), lotId, 3, List.of("Chainsaw"));
        badCoordinator.put("coordinator", "Nobody " + tag);
        call(postJson(BASE, badCoordinator)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNKNOWN_COORDINATOR"));

        // Plan it: the permit and location come from the lot.
        JsonNode created = body(call(postJson(BASE, order(today.plusDays(2), lotId, 2, List.of("chainsaw", "Skidder"))))
                .andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        assertThat(created.get("workOrderId").asText()).startsWith("WO-");
        assertThat(created.get("status").asText()).isEqualTo("PLANNED");
        assertThat(created.get("permitId").asText()).isEqualTo(permitNo);
        assertThat(created.get("siteLot").asText()).isEqualTo(site + " / Lot 4");
        assertThat(created.get("teamLeader").asText()).isEqualTo(coordinator);
        assertThat(created.get("latitude").decimalValue()).isNotNull();
        assertThat(created.get("equipment").toString()).isEqualTo("[\"Chainsaw\",\"Skidder\"]");
        assertThat(created.get("history").get(0).get("action").asText()).isEqualTo("CREATED");

        // Change it (with the version).
        Map<String, Object> change = order(today.plusDays(3), lotId, 2, List.of("Chainsaw", "Winch"));
        change.put("version", created.get("version").asLong() + 5);
        call(putJson(BASE + "/{id}", change, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        change.put("version", created.get("version").asLong());
        JsonNode changed = body(call(putJson(BASE + "/{id}", change, id)).andExpect(status().isOk()));
        assertThat(changed.get("scheduledDate").asText()).isEqualTo(today.plusDays(3).toString());
        assertThat(changed.get("equipment").toString()).isEqualTo("[\"Chainsaw\",\"Winch\"]");

        // Trees: approved ones of the lot, up to the target.
        long t1 = tree(lotId, "APPROVED");
        long t2 = tree(lotId, "APPROVED");
        long t3 = tree(lotId, "APPROVED");
        long pending = tree(lotId, "PENDING_APPROVAL");
        long otherLot = tree(bareLotId, "APPROVED");
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(pending)), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TREE_NOT_APPROVED"));
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(otherLot)), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TREE_NOT_ON_LOT"));
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(t1)), id)).andExpect(status().isOk());
        JsonNode trees = body(call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(t2)), id)).andExpect(status().isOk()));
        assertThat(trees).hasSize(2);
        assertThat(trees.get(0).get("status").asText()).isEqualTo("ASSIGNED");
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(t3)), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TARGET_REACHED"));
        Map<String, Object> tooFew = order(today.plusDays(3), lotId, 1, List.of("Chainsaw"));
        tooFew.put("version", body(call(getJson(BASE + "/{id}", id)).andExpect(status().isOk())).get("version").asLong());
        call(putJson(BASE + "/{id}", tooFew, id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details.field").value("targetTrees"));

        // A tree can be on one open order only.
        long other = body(call(postJson(BASE, order(today.plusDays(4), lotId, 5, List.of("Chainsaw")))).andExpect(status().isCreated()))
                .get("id").asLong();
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(t1)), other)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TREE_ASSIGNED"));

        // PLANNED → IN_PROGRESS → COMPLETED.
        call(postJson(BASE + "/{id}/complete", Map.of(), id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BAD_STATUS"));
        call(postJson(BASE + "/{id}/start", Map.of("note", "Crew on site at 7"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        call(postJson(BASE + "/{id}/start", Map.of(), id)).andExpect(status().isConflict());
        Map<String, Object> move = order(today.plusDays(3), bareLotId, 2, List.of("Chainsaw"));
        move.put("version", body(call(getJson(BASE + "/{id}", id)).andExpect(status().isOk())).get("version").asLong());
        call(putJson(BASE + "/{id}", move, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOT_LOCKED"));
        JsonNode done = body(call(postJson(BASE + "/{id}/complete", Map.of(), id)).andExpect(status().isOk()));
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("history").findValuesAsText("action")).containsExactly("CREATED", "UPDATED", "STARTED", "COMPLETED");
        assertThat(done.get("history").get(2).get("note").asText()).isEqualTo("Crew on site at 7");
        assertThat(done.get("assignedTrees").asInt()).isZero();
        assertThat(body(call(getJson(BASE + "/{id}/trees", id))).findValuesAsText("status")).containsOnly("RELEASED");
        call(putJson(BASE + "/{id}", change, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLOSED"));

        // The tree is free again for the other order.
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(t1)), other)).andExpect(status().isOk());

        // The list, filtered.
        JsonNode list = body(call(getJson(BASE + "?teamId=" + teamCode + "&status=COMPLETED")).andExpect(status().isOk()));
        assertThat(list.get("items").findValuesAsText("id")).containsExactly(String.valueOf(id));
        call(getJson(BASE + "?status=NOPE")).andExpect(status().isBadRequest());
    }

    @Test
    void cancelNeedsApproverAndReasonAndExpiredPermitsBlockWork() throws Exception {
        LocalDate today = CompanyClock.today();
        long id = body(call(postJson(BASE, order(today.plusDays(1), lotId, 4, List.of("Chainsaw")))).andExpect(status().isCreated()))
                .get("id").asLong();

        // The team can't be made inactive while it has open work.
        Map<String, Object> off = new LinkedHashMap<>();
        off.put("code", teamCode);
        off.put("name", "Felling team " + tag);
        off.put("leader", coordinator);
        off.put("members", 6);
        off.put("active", false);
        off.put("version", body(call(getJson(TEAMS + "/{id}", teamCode)).andExpect(status().isOk())).get("version").asLong());
        call(putJson(TEAMS + "/{id}", off, teamCode)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TEAM_IN_USE"));

        // Cancelling needs APPROVE: the field team may not.
        signInAs("FIELD_TEAM");
        call(postJson(BASE + "/{id}/cancel", Map.of("note", "Access road flooded after rain."), id)).andExpect(status().isForbidden());
        signInAs("FORESTRY_SUPERVISOR");
        call(postJson(BASE + "/{id}/cancel", Map.of("note", "flood"), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode cancelled = body(call(postJson(BASE + "/{id}/cancel", Map.of("note", "Access road flooded after rain."), id))
                .andExpect(status().isOk()));
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("cancelReason").asText()).isEqualTo("Access road flooded after rain.");
        call(postJson(BASE + "/{id}/cancel", Map.of("note", "Access road flooded after rain."), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BAD_STATUS"));

        // Now the team has no open work and can be made inactive; it leaves the drop-downs.
        call(putJson(TEAMS + "/{id}", off, teamCode)).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        assertThat(body(call(getJson(TEAMS))).findValuesAsText("id")).doesNotContain(teamCode);
        assertThat(body(call(getJson(TEAMS + "?includeInactive=true"))).findValuesAsText("id")).contains(teamCode);
        call(postJson(BASE, order(today.plusDays(1), lotId, 4, List.of("Chainsaw")))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNKNOWN_TEAM"));
        off.put("active", true);
        off.put("version", body(call(getJson(TEAMS + "/{id}", teamCode)).andExpect(status().isOk())).get("version").asLong());
        call(putJson(TEAMS + "/{id}", off, teamCode)).andExpect(status().isOk());

        // BR-06: a planned order can't start once its permit is suspended, and no new order can be planned on it.
        long planned = body(call(postJson(BASE, order(today.plusDays(1), lotId, 4, List.of("Chainsaw")))).andExpect(status().isCreated()))
                .get("id").asLong();
        jdbc.update("UPDATE licence.felling_permits SET status = 'SUSPENDED' WHERE id = ?", permitId);
        call(postJson(BASE + "/{id}/start", Map.of(), planned)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERMIT_NOT_VALID"));
        call(postJson(BASE, order(today.plusDays(1), lotId, 4, List.of("Chainsaw")))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERMIT_NOT_VALID"));
    }

    @Test
    void workOrderUpdateRequiresCurrentVersion() throws Exception {
        LocalDate today = CompanyClock.today();
        JsonNode created = body(call(postJson(BASE, order(today.plusDays(1), lotId, 4, List.of("Chainsaw"))))
                .andExpect(status().isCreated()));
        long id = created.get("id").asLong();
        long version = created.get("version").asLong();

        Map<String, Object> change = order(today.plusDays(2), lotId, 5, List.of("Winch"));
        call(putJson(BASE + "/{id}", change, id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT")).andExpect(jsonPath("$.details.field").value("version"));

        change.put("version", version + 1);
        call(putJson(BASE + "/{id}", change, id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        JsonNode unchanged = body(call(getJson(BASE + "/{id}", id)).andExpect(status().isOk()));
        assertThat(unchanged.get("version").asLong()).isEqualTo(version);
        assertThat(unchanged.get("targetTrees").asInt()).isEqualTo(4);
        assertThat(unchanged.get("history").findValuesAsText("action")).containsExactly("CREATED");

        change.put("version", version);
        JsonNode updated = body(call(putJson(BASE + "/{id}", change, id)).andExpect(status().isOk()));
        assertThat(updated.get("version").asLong()).isEqualTo(version + 1);
        assertThat(updated.get("targetTrees").asInt()).isEqualTo(5);
        assertThat(updated.get("history").findValuesAsText("action")).containsExactly("CREATED", "UPDATED");

        call(putJson(BASE + "/{id}", change, id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void teamUpdateRequiresCurrentVersion() throws Exception {
        JsonNode original = body(call(getJson(TEAMS + "/{id}", teamCode)).andExpect(status().isOk()));
        long version = original.get("version").asLong();
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("code", teamCode);
        change.put("name", "Updated felling team " + tag);
        change.put("leader", coordinator);
        change.put("members", 8);
        change.put("active", true);

        call(putJson(TEAMS + "/{id}", change, teamCode)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT")).andExpect(jsonPath("$.details.field").value("version"));
        change.put("version", version + 1);
        call(putJson(TEAMS + "/{id}", change, teamCode)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        JsonNode unchanged = body(call(getJson(TEAMS + "/{id}", teamCode)).andExpect(status().isOk()));
        assertThat(unchanged.get("name").asText()).isEqualTo(original.get("name").asText());
        assertThat(unchanged.get("members").asInt()).isEqualTo(6);
        assertThat(unchanged.get("version").asLong()).isEqualTo(version);

        change.put("version", version);
        JsonNode updated = body(call(putJson(TEAMS + "/{id}", change, teamCode)).andExpect(status().isOk()));
        assertThat(updated.get("members").asInt()).isEqualTo(8);
        assertThat(updated.get("version").asLong()).isEqualTo(version + 1);
        call(putJson(TEAMS + "/{id}", change, teamCode)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void plannedOrderCannotChangeLotAfterTreesAreAssigned() throws Exception {
        LocalDate today = CompanyClock.today();
        JsonNode created = body(call(postJson(BASE, order(today.plusDays(1), alternativeLotId, 4, List.of("Chainsaw"))))
                .andExpect(status().isCreated()));
        long id = created.get("id").asLong();

        Map<String, Object> move = order(today.plusDays(1), lotId, 4, List.of("Chainsaw"));
        move.put("version", created.get("version").asLong());
        JsonNode moved = body(call(putJson(BASE + "/{id}", move, id)).andExpect(status().isOk()));
        assertThat(moved.get("siteLotId").asText()).isEqualTo(String.valueOf(lotId));

        long treeId = tree(lotId, "APPROVED");
        call(postJson(BASE + "/{id}/trees", Map.of("treeId", String.valueOf(treeId)), id)).andExpect(status().isOk());
        JsonNode before = body(call(getJson(BASE + "/{id}", id)).andExpect(status().isOk()));

        move.put("siteLotId", alternativeLotId);
        move.put("version", before.get("version").asLong());
        call(putJson(BASE + "/{id}", move, id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LOT_LOCKED")).andExpect(jsonPath("$.details.field").value("siteLotId"));

        JsonNode after = body(call(getJson(BASE + "/{id}", id)).andExpect(status().isOk()));
        assertThat(after.get("siteLotId").asText()).isEqualTo(String.valueOf(lotId));
        assertThat(after.get("status").asText()).isEqualTo("PLANNED");
        assertThat(after.get("assignedTrees").asInt()).isEqualTo(1);
        assertThat(after.get("version").asLong()).isEqualTo(before.get("version").asLong());
        assertThat(after.get("history").findValuesAsText("action")).containsExactly("CREATED", "UPDATED");
        JsonNode assigned = body(call(getJson(BASE + "/{id}/trees", id)).andExpect(status().isOk()));
        assertThat(assigned).hasSize(1);
        assertThat(assigned.get(0).get("treeId").asText()).isEqualTo(String.valueOf(treeId));
        assertThat(assigned.get(0).get("status").asText()).isEqualTo("ASSIGNED");
    }

    @Test
    void equipmentUpdatesKeepRemovedRowsAndReactivateThem() throws Exception {
        LocalDate today = CompanyClock.today();

        JsonNode created = body(call(postJson(BASE,
                order(today.plusDays(1), lotId, 4, List.of("Chainsaw", "Winch"))))
                .andExpect(status().isCreated()));

        long id = created.get("id").asLong();

        Long winchId = jdbc.queryForObject(
                "SELECT id FROM felling.work_order_equipment WHERE work_order_id = ? AND equipment = 'Winch'",
                Long.class, id);

        Map<String, Object> change = order(
                today.plusDays(1), lotId, 4, List.of("Chainsaw", "Skidder"));

        change.put("version", created.get("version").asLong());

        JsonNode updated = body(call(putJson(BASE + "/{id}", change, id))
                .andExpect(status().isOk()));

        assertThat(updated.get("equipment").toString())
                .isEqualTo("[\"Chainsaw\",\"Skidder\"]");

        assertThat(jdbc.queryForObject(
                "SELECT active FROM felling.work_order_equipment WHERE id = ?",
                Boolean.class, winchId)).isFalse();

        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM felling.work_order_equipment WHERE work_order_id = ?",
                Long.class, id)).isEqualTo(3L);

        change.put("equipment", List.of("Chainsaw", "Winch"));
        change.put("version", updated.get("version").asLong());

        JsonNode restored = body(call(putJson(BASE + "/{id}", change, id))
                .andExpect(status().isOk()));

        assertThat(restored.get("equipment").toString())
                .isEqualTo("[\"Chainsaw\",\"Winch\"]");

        assertThat(jdbc.queryForObject(
                "SELECT active FROM felling.work_order_equipment WHERE id = ?",
                Boolean.class, winchId)).isTrue();

        assertThat(jdbc.queryForObject(
                "SELECT id FROM felling.work_order_equipment WHERE work_order_id = ? AND equipment = 'Winch'",
                Long.class, id)).isEqualTo(winchId);

        assertThat(jdbc.queryForObject(
                "SELECT active FROM felling.work_order_equipment WHERE work_order_id = ? AND equipment = 'Skidder'",
                Boolean.class, id)).isFalse();

        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM felling.work_order_equipment WHERE work_order_id = ?",
                Long.class, id)).isEqualTo(3L);
    }
}
