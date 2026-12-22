package lk.timbertrack.felling.fr15_work_orders.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.businessrules.br06_expired_licence_block.ExpiredLicenceBlockRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderFormOptions;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderInput;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeView;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderView;
import lk.timbertrack.felling.fr15_work_orders.service.TeamService.Person;
import lk.timbertrack.felling.fr15_work_orders.service.TeamService.TeamRef;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-15 felling work orders (screen S-04.1): which team fells which lot, when, with what equipment, and who coordinates
 * it. PLANNED → IN_PROGRESS (start) → COMPLETED, or CANCELLED with a reason; never deleted (BR-09). BR-06: the lot's
 * felling permit must be ACTIVE and not expired to plan or start work. Lots and permits are read by SQL.
 */
@Service
public class WorkOrderService {

    public static final String TABLE = "felling.work_orders";
    /** BR-09: same minimum as the frontend. */
    public static final int REASON_MIN = 10;
    /** The frontend's EQUIPMENT list (until the FR-18 equipment register exists). */
    public static final List<String> EQUIPMENT = List.of("Chainsaw", "Skidder", "Log loader", "Winch", "Tractor and trailer");
    public static final Set<String> STATUSES = Set.of("PLANNED", "IN_PROGRESS", "COMPLETED", "CANCELLED");
    private static final Set<String> OPEN = Set.of("PLANNED", "IN_PROGRESS");

    /** A work order as FR-16 (felled trees) needs it. */
    public record WorkOrderRef(Long id, String workOrderId, Long lotId, Long permitId, Long teamId, String status) {
    }

    /** A lot with its current felling permit: the newest one not rejected, preferring one still in use (as FR-10). */
    private static final String LOTS = """
            SELECT lo.id, lo.status AS lot_status, lo.site_id, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS label,
                   COALESCE(lo.latitude, s.latitude) AS latitude, COALESCE(lo.longitude, s.longitude) AS longitude,
                   pm.id AS permit_id, pm.permit_no, pm.status AS permit_status, pm.expires_on
              FROM site.lots lo
              JOIN site.sites s ON s.id = lo.site_id
              LEFT JOIN LATERAL (
                    SELECT p.id, p.permit_no, p.status, p.expires_on
                      FROM licence.permit_lots pl
                      JOIN licence.felling_permits p ON p.id = pl.permit_id
                     WHERE pl.lot_id = lo.id AND p.status <> 'REJECTED'
                     ORDER BY (p.status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'DRAFT')) DESC, p.valid_from DESC NULLS LAST, p.id DESC
                     LIMIT 1) pm ON true
            """;

    private static final String COLUMNS = """
            SELECT w.id, w.wo_no, w.planned_start, w.lot_id, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_lot,
                   p.permit_no, COALESCE(lo.latitude, s.latitude) AS latitude, COALESCE(lo.longitude, s.longitude) AS longitude,
                   t.team_code, COALESCE(t.name, t.team_code) AS team_name, lu.full_name AS team_leader, w.coordinator,
                   w.target_trees, w.instructions, w.status, w.cancel_reason, cu.full_name AS created_by_name, w.created_at, w.version,
                   (SELECT count(*) FROM felling.work_order_trees wt WHERE wt.work_order_id = w.id AND wt.status <> 'RELEASED') AS assigned
              FROM felling.work_orders w
              LEFT JOIN site.lots lo ON lo.id = w.lot_id
              LEFT JOIN site.sites s ON s.id = COALESCE(lo.site_id, w.site_id)
              LEFT JOIN licence.felling_permits p ON p.id = w.permit_id
              LEFT JOIN felling.teams t ON t.id = w.team_id
              LEFT JOIN auth.users lu ON lu.id = t.leader_user_id
              LEFT JOIN auth.users cu ON cu.id = w.created_by
            """;

    private record Lot(Long id, String status, Long siteId, String label, BigDecimal latitude, BigDecimal longitude, Long permitId,
            String permitNo, String permitStatus, LocalDate expiresOn) {

        boolean ready(LocalDate today) {
            return "ACTIVE".equals(permitStatus) && (expiresOn == null || !expiresOn.isBefore(today));
        }
    }

    private record Checked(Lot lot, TeamRef team, Person coordinator, List<String> equipment, String notes) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final TeamService teams;

    public WorkOrderService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, TeamService teams) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.teams = teams;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Newest scheduled date first. Filters: q, status, teamId (code), siteLotId, from / to (scheduled date). */
    @Transactional(readOnly = true)
    public PageResponse<WorkOrderView> list(PageQuery page, String status, String teamId, Long siteLotId, LocalDate from, LocalDate to) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(w.wo_no ILIKE :q OR s.name ILIKE :q OR lo.lot_no ILIKE :q OR p.permit_no ILIKE :q OR t.name ILIKE :q "
                    + "OR t.team_code ILIKE :q OR lu.full_name ILIKE :q OR w.coordinator ILIKE :q OR cu.full_name ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("w.status = :status");
            p.addValue("status", s);
        }
        if (teamId != null && !teamId.isBlank()) {
            where.add("(upper(t.team_code) = upper(:team) OR CAST(t.id AS text) = :team)");
            p.addValue("team", teamId.trim());
        }
        if (siteLotId != null) {
            where.add("w.lot_id = :lot");
            p.addValue("lot", siteLotId);
        }
        if (from != null) {
            where.add("w.planned_start >= :from");
            p.addValue("from", from);
        }
        if (to != null) {
            where.add("w.planned_start <= :to");
            p.addValue("to", to);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM (" + COLUMNS + filter + ") c", p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<WorkOrderView> rows = jdbc.query(COLUMNS + filter + " ORDER BY w.planned_start DESC NULLS LAST, w.id DESC LIMIT :limit OFFSET :offset",
                p, (rs, i) -> view(rs));
        return new PageResponse<>(complete(rows), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public WorkOrderView get(Long id) {
        WorkOrderView v = jdbc.query(COLUMNS + " WHERE w.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).stream()
                .findFirst().orElseThrow(() -> notFound(id));
        return complete(List.of(v)).get(0);
    }

    @Transactional(readOnly = true)
    public WorkOrderFormOptions formOptions() {
        LocalDate today = CompanyClock.today();
        List<WorkOrderFormOptions.Lot> lots = jdbc.query(LOTS + " WHERE lo.status <> 'CLOSED' ORDER BY lower(COALESCE(s.name, s.site_code)), lower(lo.lot_no), lo.id",
                (rs, i) -> lot(rs)).stream()
                .map(l -> new WorkOrderFormOptions.Lot(String.valueOf(l.id()), l.label(), l.permitNo() == null ? "" : l.permitNo(),
                        l.permitStatus(), l.expiresOn(), l.ready(today), l.latitude(), l.longitude()))
                .toList();
        return new WorkOrderFormOptions(lots, teams.list(false), teams.coordinators(), EQUIPMENT);
    }

    /** Trees on the order, in the order they were added. */
    @Transactional(readOnly = true)
    public List<WorkOrderTreeView> trees(Long id) {
        get(id);
        return jdbc.query("""
                SELECT wt.id, tr.id AS tree_id, tr.tag_no, sp.common_name, tr.est_volume_m3, tr.status AS tree_status, wt.status, wt.created_at
                  FROM felling.work_order_trees wt
                  JOIN site.trees tr ON tr.id = wt.tree_id
                  LEFT JOIN admin.species sp ON sp.id = tr.species_id
                 WHERE wt.work_order_id = :id ORDER BY wt.created_at, wt.id""",
                new MapSqlParameterSource("id", id), (rs, i) -> new WorkOrderTreeView(String.valueOf(rs.getLong("id")),
                        String.valueOf(rs.getLong("tree_id")), rs.getString("tag_no"), rs.getString("common_name"), rs.getBigDecimal("est_volume_m3"),
                        rs.getString("tree_status"), rs.getString("status"), rs.getTimestamp("created_at").toInstant()));
    }

    /** For FR-16: the order a felled tree is recorded against. */
    public Optional<WorkOrderRef> ref(Long id) {
        return jdbc.query("SELECT id, wo_no, lot_id, permit_id, team_id, status FROM felling.work_orders WHERE id = :id",
                new MapSqlParameterSource("id", id), (rs, i) -> new WorkOrderRef(rs.getLong("id"), rs.getString("wo_no"),
                        rs.getObject("lot_id", Long.class), rs.getObject("permit_id", Long.class), rs.getObject("team_id", Long.class),
                        rs.getString("status"))).stream().findFirst();
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    @Transactional
    public WorkOrderView create(WorkOrderInput in) {
        LocalDate today = CompanyClock.today();
        if (in.scheduledDate().isBefore(today)) {
            throw invalid("scheduledDate", "A new work order can't be scheduled in the past");
        }
        Checked c = check(in, null);
        requireValidPermit(c.lot(), today);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO felling.work_orders (wo_no, permit_id, site_id, lot_id, team_id, planned_start, status, instructions, coordinator,
                                                 target_trees, issued_by, created_by, updated_by)
                VALUES (:no, :permit, :site, :lot, :team, :date, 'PLANNED', :notes, :coordinator, :target, :me, :me, :me) RETURNING id""",
                params(in, c).addValue("permit", c.lot().permitId()).addValue("no", references.next("WO")).addValue("me", me), Long.class);
        saveEquipment(id, c.equipment(), me);
        event(id, "CREATED", null, me);
        WorkOrderView out = get(id);
        audit.record("CREATE", TABLE, id, null, out);
        return out;
    }

    /** Change a PLANNED or IN_PROGRESS order. The lot stays once started or trees are assigned; a planned order can't move into the past. */
    @Transactional
    public WorkOrderView update(Long id, WorkOrderInput in) {
        Map<String, Object> current = lock(id);
        String status = (String) current.get("status");
        if (!OPEN.contains(status)) {
            throw new ApiException(WorkOrderErrorCode.CLOSED, "A " + status.toLowerCase(Locale.ROOT) + " work order can't be changed");
        }
        if (in.version() == null) {
            throw invalid("version", "Give the current work order version");
        }
        if (in.version() != ((Number) current.get("version")).longValue()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This work order was changed by someone else. Reload it and try again.");
        }
        Long lotId = current.get("lot_id") == null ? null : ((Number) current.get("lot_id")).longValue();
        boolean lotChanged = !in.siteLotId().equals(lotId);
        if ("IN_PROGRESS".equals(status) && lotChanged) {
            throw new ApiException(WorkOrderErrorCode.LOT_LOCKED, "The lot can't be changed once felling has started", Map.of("field", "siteLotId"));
        }
        LocalDate today = CompanyClock.today();
        LocalDate scheduled = (LocalDate) current.get("planned_start");
        if ("PLANNED".equals(status) && in.scheduledDate().isBefore(today) && !in.scheduledDate().equals(scheduled)) {
            throw invalid("scheduledDate", "A planned work order can't be moved into the past");
        }
        long assigned = assignedTrees(id);
        if (lotChanged && assigned > 0) {
            throw new ApiException(WorkOrderErrorCode.LOT_LOCKED, "The lot can't be changed while trees are assigned",
                    Map.of("field", "siteLotId"));
        }
        if (in.targetTrees() < assigned) {
            throw invalid("targetTrees", "The order already has " + assigned + " trees");
        }
        WorkOrderView before = get(id);
        Checked c = check(in, (String) current.get("coordinator"));
        Long permitId = current.get("permit_id") == null ? null : ((Number) current.get("permit_id")).longValue();
        if ("PLANNED".equals(status)) {
            requireValidPermit(c.lot(), today);
            permitId = c.lot().permitId();
        }
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE felling.work_orders SET permit_id = :permit, site_id = :site, lot_id = :lot, team_id = :team, planned_start = :date,
                       instructions = :notes, coordinator = :coordinator, target_trees = :target, version = version + 1, updated_at = now(),
                       updated_by = :me
                 WHERE id = :id""", params(in, c).addValue("permit", permitId).addValue("me", me).addValue("id", id));
        syncEquipment(id, c.equipment(), me);
        event(id, "UPDATED", null, me);
        WorkOrderView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    /** PLANNED → IN_PROGRESS. BR-06: the order's permit must still be ACTIVE and not expired; the lot must be open. */
    @Transactional
    public WorkOrderView start(Long id, String note) {
        Map<String, Object> current = lock(id);
        requireStatus(current, Set.of("PLANNED"), "started");
        Lot lot = current.get("lot_id") == null ? null : lot(((Number) current.get("lot_id")).longValue()).orElse(null);
        if (lot != null && "CLOSED".equals(lot.status())) {
            throw new ApiException(WorkOrderErrorCode.LOT_CLOSED, lot.label() + " is closed");
        }
        Map<String, Object> permit = current.get("permit_id") == null ? null : jdbc.queryForMap(
                "SELECT permit_no, status, expires_on FROM licence.felling_permits WHERE id = :id",
                new MapSqlParameterSource("id", current.get("permit_id")));
        if (permit == null) {
            throw new ApiException(WorkOrderErrorCode.NO_PERMIT, "This work order has no felling permit");
        }
        ExpiredLicenceBlockRule.check("Felling permit " + permit.get("permit_no"), (String) permit.get("status"),
                permit.get("expires_on") == null ? null : ((java.sql.Date) permit.get("expires_on")).toLocalDate(), CompanyClock.today());
        return move(id, current, "IN_PROGRESS", "STARTED", clean(note), "started_at = now(), ");
    }

    /** IN_PROGRESS → COMPLETED. Trees still only assigned are released. */
    @Transactional
    public WorkOrderView complete(Long id, String note) {
        Map<String, Object> current = lock(id);
        requireStatus(current, Set.of("IN_PROGRESS"), "completed");
        releaseTrees(id);
        return move(id, current, "COMPLETED", "COMPLETED", clean(note), "completed_at = now(), ");
    }

    /** PLANNED or IN_PROGRESS → CANCELLED, with a reason of 10+ characters. Trees still only assigned are released. */
    @Transactional
    public WorkOrderView cancel(Long id, String reasonText) {
        String reason = reasonText == null ? "" : reasonText.trim();
        if (reason.length() < REASON_MIN) {
            throw new ApiException(WorkOrderErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "note"));
        }
        Map<String, Object> current = lock(id);
        requireStatus(current, OPEN, "cancelled");
        releaseTrees(id);
        jdbc.update("UPDATE felling.work_orders SET cancel_reason = :reason WHERE id = :id",
                new MapSqlParameterSource("reason", reason).addValue("id", id));
        return move(id, current, "CANCELLED", "CANCELLED", reason, "");
    }

    /** Put an APPROVED tree of the order's lot on an open order (not on another open order, not past the target). */
    @Transactional
    public List<WorkOrderTreeView> addTree(Long id, String treeKey) {
        Map<String, Object> current = lock(id);
        String status = (String) current.get("status");
        if (!OPEN.contains(status)) {
            throw new ApiException(WorkOrderErrorCode.CLOSED, "A " + status.toLowerCase(Locale.ROOT) + " work order can't take trees");
        }
        Map<String, Object> tree = jdbc.queryForList("""
                SELECT id, tag_no, lot_id, status FROM site.trees WHERE upper(tag_no) = upper(:key) OR CAST(id AS text) = :key""",
                new MapSqlParameterSource("key", treeKey.trim())).stream().findFirst()
                .orElseThrow(() -> new ApiException(WorkOrderErrorCode.TREE_NOT_FOUND, "Tree " + treeKey + " was not found", Map.of("field", "treeId")));
        Long treeId = ((Number) tree.get("id")).longValue();
        if (current.get("lot_id") == null || ((Number) tree.get("lot_id")).longValue() != ((Number) current.get("lot_id")).longValue()) {
            throw new ApiException(WorkOrderErrorCode.TREE_NOT_ON_LOT, tree.get("tag_no") + " is not on this work order's lot", Map.of("field", "treeId"));
        }
        if (!"APPROVED".equals(tree.get("status"))) {
            throw new ApiException(WorkOrderErrorCode.TREE_NOT_APPROVED, tree.get("tag_no") + " is " + tree.get("status") + ", not APPROVED",
                    Map.of("field", "treeId"));
        }
        List<String> elsewhere = jdbc.queryForList("""
                SELECT w.wo_no FROM felling.work_order_trees wt JOIN felling.work_orders w ON w.id = wt.work_order_id
                 WHERE wt.tree_id = :tree AND wt.status = 'ASSIGNED' AND w.status IN ('PLANNED', 'IN_PROGRESS')""",
                new MapSqlParameterSource("tree", treeId), String.class);
        if (!elsewhere.isEmpty()) {
            throw new ApiException(WorkOrderErrorCode.TREE_ASSIGNED, tree.get("tag_no") + " is already on " + elsewhere.get(0), Map.of("field", "treeId"));
        }
        int target = current.get("target_trees") == null ? 0 : ((Number) current.get("target_trees")).intValue();
        if (assignedTrees(id) >= target) {
            throw new ApiException(WorkOrderErrorCode.TARGET_REACHED, "The order already has its " + target + " trees");
        }
        Long me = CurrentUser.idOrNull();
        int updated = jdbc.update("""
                UPDATE felling.work_order_trees SET status = 'ASSIGNED', version = version + 1, updated_at = now(), updated_by = :me
                 WHERE work_order_id = :id AND tree_id = :tree AND status = 'RELEASED'""",
                new MapSqlParameterSource("id", id).addValue("tree", treeId).addValue("me", me));
        if (updated == 0) {
            jdbc.update("""
                    INSERT INTO felling.work_order_trees (work_order_id, tree_id, status, created_by, updated_by)
                    VALUES (:id, :tree, 'ASSIGNED', :me, :me)""", new MapSqlParameterSource("id", id).addValue("tree", treeId).addValue("me", me));
        }
        audit.record("ADD_TREE", TABLE, id, null, Map.of("tree", tree.get("tag_no")));
        return trees(id);
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    private Checked check(WorkOrderInput in, String currentCoordinator) {
        Lot lot = lot(in.siteLotId()).orElseThrow(() -> new ApiException(WorkOrderErrorCode.UNKNOWN_LOT, "Lot " + in.siteLotId() + " was not found",
                Map.of("field", "siteLotId")));
        if ("CLOSED".equals(lot.status())) {
            throw new ApiException(WorkOrderErrorCode.LOT_CLOSED, lot.label() + " is closed", Map.of("field", "siteLotId"));
        }
        TeamRef team = teams.find(in.teamId()).filter(TeamRef::active).orElseThrow(() -> new ApiException(WorkOrderErrorCode.UNKNOWN_TEAM,
                "Team " + in.teamId() + " does not exist or is not active", Map.of("field", "teamId")));
        String name = in.coordinator().trim();
        Person coordinator = teams.coordinator(name).orElse(null);
        if (coordinator == null && !(currentCoordinator != null && currentCoordinator.equalsIgnoreCase(name))) {
            throw new ApiException(WorkOrderErrorCode.UNKNOWN_COORDINATOR, name + " can't coordinate felling", Map.of("field", "coordinator"));
        }
        Set<String> equipment = new LinkedHashSet<>();
        for (String item : in.equipment()) {
            String known = EQUIPMENT.stream().filter(e -> e.equalsIgnoreCase(item.trim())).findFirst()
                    .orElseThrow(() -> invalid("equipment", "Unknown equipment " + item));
            equipment.add(known);
        }
        String notes = in.notes() == null || in.notes().isBlank() ? null : in.notes().trim();
        return new Checked(lot, team, coordinator == null ? new Person(null, name) : coordinator, List.copyOf(equipment), notes);
    }

    /** BR-06 for new or re-planned work: the lot must have a permit that is ACTIVE and not expired. */
    private static void requireValidPermit(Lot lot, LocalDate today) {
        if (lot.permitId() == null) {
            throw new ApiException(WorkOrderErrorCode.NO_PERMIT, lot.label() + " has no felling permit", Map.of("field", "siteLotId"));
        }
        ExpiredLicenceBlockRule.check("Felling permit " + lot.permitNo(), lot.permitStatus(), lot.expiresOn(), today);
    }

    private static void requireStatus(Map<String, Object> current, Set<String> allowed, String verb) {
        String status = (String) current.get("status");
        if (!allowed.contains(status)) {
            throw new ApiException(WorkOrderErrorCode.BAD_STATUS, "A " + status.toLowerCase(Locale.ROOT).replace('_', ' ')
                    + " work order can't be " + verb);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private WorkOrderView move(Long id, Map<String, Object> current, String to, String action, String note, String extraSet) {
        Long me = CurrentUser.idOrNull();
        jdbc.update("UPDATE felling.work_orders SET status = :to, " + extraSet
                + "version = version + 1, updated_at = now(), updated_by = :me WHERE id = :id",
                new MapSqlParameterSource("to", to).addValue("me", me).addValue("id", id));
        event(id, action, note, me);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", to);
        if (note != null) {
            after.put("note", note);
        }
        audit.record(action.equals("STARTED") ? "START" : action.equals("COMPLETED") ? "COMPLETE" : "CANCEL", TABLE, id,
                Map.of("status", current.get("status")), after);
        return get(id);
    }

    private Optional<Lot> lot(Long id) {
        return jdbc.query(LOTS + " WHERE lo.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> lot(rs)).stream().findFirst();
    }

    private Map<String, Object> lock(Long id) {
        return jdbc.queryForList("""
                SELECT status, version, lot_id, permit_id, planned_start, coordinator, target_trees FROM felling.work_orders
                 WHERE id = :id FOR NO KEY UPDATE""", new MapSqlParameterSource("id", id)).stream().findFirst()
                .map(row -> {
                    Object date = row.get("planned_start");
                    if (date instanceof java.sql.Date d) {
                        row.put("planned_start", d.toLocalDate());
                    }
                    return row;
                })
                .orElseThrow(() -> notFound(id));
    }

    private long assignedTrees(Long id) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM felling.work_order_trees WHERE work_order_id = :id AND status <> 'RELEASED'",
                new MapSqlParameterSource("id", id), Long.class);
        return n == null ? 0 : n;
    }

    private void releaseTrees(Long id) {
        jdbc.update("""
                UPDATE felling.work_order_trees SET status = 'RELEASED', version = version + 1, updated_at = now(), updated_by = :me
                 WHERE work_order_id = :id AND status = 'ASSIGNED'""",
                new MapSqlParameterSource("id", id).addValue("me", CurrentUser.idOrNull()));
    }

    private void syncEquipment(Long id, List<String> equipment, Long me) {
        List<String> keep = equipment.stream()
                .map(item -> item.toLowerCase(Locale.ROOT))
                .toList();

        MapSqlParameterSource params = new MapSqlParameterSource("id", id)
                .addValue("me", me);

        String sql = """
                UPDATE felling.work_order_equipment
                   SET active = false,
                       version = version + 1,
                       updated_at = now(),
                       updated_by = :me
                 WHERE work_order_id = :id AND active = true
                """;

        if (!keep.isEmpty()) {
            sql += " AND lower(equipment) NOT IN (:keep)";
            params.addValue("keep", keep);
        }

        jdbc.update(sql, params);
        saveEquipment(id, equipment, me);
    }

    private void saveEquipment(Long id, List<String> equipment, Long me) {
        for (String item : equipment) {
            jdbc.update("""
                    INSERT INTO felling.work_order_equipment AS we
                        (work_order_id, equipment, quantity, created_by, updated_by)
                    VALUES (:id, :item, 1, :me, :me)
                    ON CONFLICT (work_order_id, lower(equipment)) DO UPDATE
                       SET active = true,
                           equipment = EXCLUDED.equipment,
                           quantity = EXCLUDED.quantity,
                           version = we.version + 1,
                           updated_at = now(),
                           updated_by = EXCLUDED.updated_by
                     WHERE NOT we.active""", new MapSqlParameterSource("id", id).addValue("item", item).addValue("me", me));
        }
    }

    private void event(Long id, String action, String note, Long by) {
        jdbc.update("""
                INSERT INTO felling.work_order_events (work_order_id, event, note, by_user, created_by, updated_by)
                VALUES (:id, :action, :note, :by, :by, :by)""",
                new MapSqlParameterSource("id", id).addValue("action", action).addValue("note", note).addValue("by", by));
    }

    /** Adds equipment and history to rows read without them. */
    private List<WorkOrderView> complete(List<WorkOrderView> rows) {
        if (rows.isEmpty()) {
            return rows;
        }
        List<Long> ids = rows.stream().map(v -> Long.valueOf(v.id())).toList();
        MapSqlParameterSource p = new MapSqlParameterSource("ids", ids);
        Map<Long, List<String>> equipment = new LinkedHashMap<>();
        jdbc.query("SELECT work_order_id, equipment FROM felling.work_order_equipment WHERE work_order_id IN (:ids) AND active = true ORDER BY id", p,
                rs -> {
                    equipment.computeIfAbsent(rs.getLong("work_order_id"), k -> new ArrayList<>()).add(rs.getString("equipment"));
                });
        Map<Long, List<WorkOrderView.Event>> history = new LinkedHashMap<>();
        jdbc.query("""
                SELECT e.work_order_id, e.event, u.full_name, e.at, e.note FROM felling.work_order_events e
                  LEFT JOIN auth.users u ON u.id = e.by_user WHERE e.work_order_id IN (:ids) ORDER BY e.at, e.id""", p, rs -> {
                    history.computeIfAbsent(rs.getLong("work_order_id"), k -> new ArrayList<>()).add(new WorkOrderView.Event(rs.getString("event"),
                            rs.getString("full_name") == null ? "" : rs.getString("full_name"), rs.getTimestamp("at").toInstant(), rs.getString("note")));
                });
        return rows.stream().map(v -> {
            Long id = Long.valueOf(v.id());
            return new WorkOrderView(v.id(), v.workOrderId(), v.scheduledDate(), v.siteLotId(), v.siteLot(), v.permitId(), v.latitude(),
                    v.longitude(), v.teamId(), v.teamName(), v.teamLeader(), v.coordinator(), equipment.getOrDefault(id, List.of()),
                    v.targetTrees(), v.assignedTrees(), v.notes(), v.status(), v.cancelReason(), v.createdBy(), v.createdAt(),
                    history.getOrDefault(id, List.of()), v.version());
        }).toList();
    }

    private static MapSqlParameterSource params(WorkOrderInput in, Checked c) {
        return new MapSqlParameterSource("site", c.lot().siteId()).addValue("lot", c.lot().id()).addValue("team", c.team().id())
                .addValue("date", in.scheduledDate()).addValue("notes", c.notes()).addValue("coordinator", c.coordinator().name())
                .addValue("target", in.targetTrees());
    }

    private static String clean(String note) {
        return note == null || note.isBlank() ? null : note.trim();
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(WorkOrderErrorCode.INVALID_INPUT, message, Map.of("field", field));
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Work order " + id + " was not found");
    }

    private static Lot lot(ResultSet rs) throws SQLException {
        return new Lot(rs.getLong("id"), rs.getString("lot_status"), rs.getLong("site_id"), rs.getString("label"), rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"), rs.getObject("permit_id", Long.class), rs.getString("permit_no"), rs.getString("permit_status"),
                rs.getObject("expires_on", LocalDate.class));
    }

    private static WorkOrderView view(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new WorkOrderView(String.valueOf(rs.getLong("id")), rs.getString("wo_no"), rs.getObject("planned_start", LocalDate.class),
                rs.getObject("lot_id") == null ? "" : String.valueOf(rs.getLong("lot_id")), rs.getString("site_lot"),
                rs.getString("permit_no") == null ? "" : rs.getString("permit_no"), rs.getBigDecimal("latitude"), rs.getBigDecimal("longitude"),
                rs.getString("team_code"), rs.getString("team_name"), rs.getString("team_leader") == null ? "" : rs.getString("team_leader"),
                rs.getString("coordinator") == null ? "" : rs.getString("coordinator"), List.of(), rs.getInt("target_trees"), rs.getInt("assigned"),
                rs.getString("instructions") == null ? "" : rs.getString("instructions"), rs.getString("status"), rs.getString("cancel_reason"),
                rs.getString("created_by_name"), created == null ? null : created.toInstant(), List.of(), rs.getLong("version"));
    }
}
