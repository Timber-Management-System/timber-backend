package lk.timbertrack.felling.fr16_felled_trees.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedAttemptLog;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.businessrules.br10_entry_deadline.EntryDeadlineRule;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService.WorkOrderRef;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeInput;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeView;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeView.Change;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeView.Event;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeView.Quota;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryInput;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.RecordFellingResponse;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaService;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-16 Felled trees as the page uses them (GET / POST / PUT /felling/felled-trees, POST .../{id}/void).
 * Recording a felled tree is one transaction:
 * <ol>
 *   <li>the FR-11 tree exists, is APPROVED (FR-12), is not a protected species (BR-02) and has no live record;</li>
 *   <li>its volume (BR-13 Huber from length and mid diameter) is taken from the lot's permit quota through FR-06
 *       (BR-01, BR-06); over the quota nothing is saved and FR-06 keeps a BLOCKED entry;</li>
 *   <li>the tree, and its work order line, are marked FELLED.</li>
 * </ol>
 * Nothing is deleted (BR-09): a mistake is corrected with a reason (a bigger volume takes the extra from the quota) or
 * the record is voided, which frees the tree. FR-06 has no way to give quota back, so a void or a smaller volume keeps
 * it counted; the history says so. FR-17 moves a record to LOGGED when its logs are tagged ({@link #markLogged}).
 */
@Service
public class FelledTreeRecordService {

    public static final String TABLE = "felling.felled_trees";
    static final int REASON_MIN = 10;
    private static final Set<String> OPEN_WORK_ORDER = Set.of("PLANNED", "IN_PROGRESS");
    private static final Map<String, String> SORTS = Map.of("id", "ft.id", "recordId", "ft.record_no", "fellingDate", "ft.felled_on",
            "volumeM3", "ft.total_volume_m3", "status", "ft.status", "treeId", "t.tag_no", "createdAt", "ft.created_at");
    private static final TypeReference<List<Change>> CHANGES = new TypeReference<>() { };

    private static final String FROM = """
              FROM felling.felled_trees ft
              LEFT JOIN site.trees t ON t.id = ft.tree_id
              LEFT JOIN site.lots lo ON lo.id = COALESCE(ft.lot_id, t.lot_id)
              LEFT JOIN site.sites s ON s.id = lo.site_id
              LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
              LEFT JOIN licence.felling_permits p ON p.id = COALESCE(ft.permit_id, wo.permit_id)
              LEFT JOIN admin.species sp ON sp.id = COALESCE(ft.species_id, t.species_id)
              LEFT JOIN felling.teams tm ON tm.id = COALESCE(ft.team_id, wo.team_id)
              LEFT JOIN auth.users cu ON cu.id = ft.coordinator_id
              LEFT JOIN auth.users ru ON ru.id = ft.created_by
            """;

    private static final String COLUMNS = """
            SELECT ft.id, ft.record_no, ft.felled_on, ft.work_order_id, wo.wo_no, lo.id AS lot_id,
                   COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_lot, p.permit_no, ft.tree_id, t.tag_no,
                   sp.common_name AS species, tm.team_code, COALESCE(tm.name, tm.team_code) AS team_name,
                   COALESCE(cu.full_name, wo.coordinator) AS coordinator, ft.actual_length_m, ft.actual_diameter_cm,
                   ft.total_volume_m3, ft.log_count, ft.remarks, ft.status, ru.full_name AS recorded_by, ft.created_at, ft.version
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final QuotaService quota;
    private final WorkOrderService workOrders;
    private final SettingsService settings;
    private final ObjectMapper json;
    private final ProtectedAttemptLog attempts;

    public FelledTreeRecordService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references,
            QuotaService quota, WorkOrderService workOrders, SettingsService settings, ObjectMapper json, ProtectedAttemptLog attempts) {
        this.attempts = attempts;
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.quota = quota;
        this.workOrders = workOrders;
        this.settings = settings;
        this.json = json;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /**
     * Newest felling first. Filters: q (record, tree, species, site, lot, permit or work order), status, siteLotId,
     * treeRecordId, workOrderId, from / to (felling date).
     */
    @Transactional(readOnly = true)
    public PageResponse<FelledTreeView> list(PageQuery page, Map<String, String> params) {
        List<String> where = new ArrayList<>();
        where.add("true");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(page.q())) {
            where.add("(ft.record_no ILIKE :q OR t.tag_no ILIKE :q OR sp.common_name ILIKE :q OR s.name ILIKE :q OR lo.lot_no ILIKE :q"
                    + " OR p.permit_no ILIKE :q OR wo.wo_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (has(params.get("status"))) {
            where.add("ft.status = :status");
            p.addValue("status", params.get("status").trim().toUpperCase(Locale.ROOT));
        }
        addIdFilter(where, p, params.get("siteLotId"), "lo.id", "lot");
        addIdFilter(where, p, params.get("treeRecordId"), "ft.tree_id", "tree");
        addIdFilter(where, p, params.get("workOrderId"), "ft.work_order_id", "wo");
        if (has(params.get("from"))) {
            where.add("ft.felled_on >= :from");
            p.addValue("from", LocalDate.parse(params.get("from").trim()));
        }
        if (has(params.get("to"))) {
            where.add("ft.felled_on <= :to");
            p.addValue("to", LocalDate.parse(params.get("to").trim()));
        }
        String condition = String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) " + FROM + " WHERE " + condition, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + FROM + " WHERE " + condition + " ORDER BY " + orderBy(page.sort())
                + " LIMIT :limit OFFSET :offset", p, (rs, i) -> row(rs));
        return new PageResponse<>(withHistory(rows), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public FelledTreeView get(Long id) {
        return find(id).orElseThrow(() -> notFound(id));
    }

    private Optional<FelledTreeView> find(Long id) {
        List<Row> rows = jdbc.query(COLUMNS + FROM + " WHERE ft.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> row(rs));
        return rows.isEmpty() ? Optional.empty() : Optional.of(withHistory(rows).get(0));
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    @Transactional
    public FelledTreeView create(FelledTreeInput in) {
        Long me = CurrentUser.idOrNull();
        TreeRow tree = lockTree(in.treeRecordId());
        if ("PROTECTED".equals(tree.status()) || tree.protectedTree()) {
            attempts.recordTree(tree.id(), ProtectedAttemptLog.Source.FELLED_TREE);
            throw new ApiException(FelledTreeErrorCode.TREE_PROTECTED, "Tree " + tree.tag() + " is a protected species and can't be felled (BR-02)",
                    Map.of("field", "treeRecordId"));
        }
        boolean live = Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM felling.felled_trees WHERE tree_id = :tree AND status <> 'VOIDED')",
                new MapSqlParameterSource("tree", tree.id()), Boolean.class));
        if ("FELLED".equals(tree.status()) || live) {
            throw new ApiException(FelledTreeErrorCode.TREE_ALREADY_FELLED, "Tree " + tree.tag() + " has already been recorded as felled",
                    Map.of("field", "treeRecordId"));
        }
        if (!"APPROVED".equals(tree.status())) {
            throw new ApiException(FelledTreeErrorCode.TREE_NOT_APPROVED, "Tree " + tree.tag() + " has not been approved for felling",
                    Map.of("field", "treeRecordId"));
        }
        if (tree.species() == null) {
            throw new ApiException(FelledTreeErrorCode.INVALID_INPUT, "Tree " + tree.tag() + " has no species in the survey",
                    Map.of("field", "treeRecordId"));
        }
        WorkOrderRef order = workOrder(in.workOrderId(), tree.lotId());
        Long permitId = order != null && order.permitId() != null ? order.permitId() : lotPermit(tree.lotId());
        if (permitId == null) {
            throw new ApiException(FelledTreeErrorCode.NO_PERMIT, "The lot of tree " + tree.tag() + " has no felling permit");
        }
        EntryDeadlineRule.check(in.fellingDate(), CompanyClock.today(), settings.entryDeadlineDays());     // BR-10
        Long teamId = teamId(in.teamId());
        Long coordinatorId = coordinatorId(in.coordinator());
        BigDecimal volume = volume(in);

        // BR-01 / BR-06: over the quota this throws (FR-06 logs the BLOCKED attempt) and nothing below is saved.
        RecordFellingResponse taken = quota.record(new FellingEntryInput(String.valueOf(permitId), in.fellingDate(), tree.species(),
                in.logCount(), volume, null));
        Long entryId = Long.valueOf(taken.entry().id());

        Long id = jdbc.queryForObject("""
                INSERT INTO felling.felled_trees (record_no, work_order_id, tree_id, species_id, felled_on, total_volume_m3, lot_id, permit_id,
                                                  team_id, coordinator_id, actual_length_m, actual_diameter_cm, log_count, remarks, status,
                                                  felling_entry_id, created_by, updated_by)
                VALUES (:no, :wo, :tree, :species, :date, :volume, :lot, :permit, :team, :coordinator, :length, :diameter, :logs, :remarks,
                        'PENDING_LOGS', :entry, :me, :me) RETURNING id
                """, new MapSqlParameterSource("no", references.next("FT")).addValue("wo", order == null ? null : order.id(), Types.BIGINT)
                .addValue("tree", tree.id()).addValue("species", tree.speciesId()).addValue("date", in.fellingDate())
                .addValue("volume", volume).addValue("lot", tree.lotId()).addValue("permit", permitId).addValue("team", teamId)
                .addValue("coordinator", coordinatorId).addValue("length", in.actualLength()).addValue("diameter", in.actualDiameter())
                .addValue("logs", in.logCount()).addValue("remarks", clean(in.remarks())).addValue("entry", entryId)
                .addValue("me", me, Types.BIGINT), Long.class);
        jdbc.update("UPDATE licence.felling_entries SET felled_tree_id = :ft WHERE id = :entry AND felled_tree_id IS NULL",
                new MapSqlParameterSource("ft", id).addValue("entry", entryId));
        setTreeStatus(tree.id(), "APPROVED", "FELLED", "ASSIGNED", "FELLED", me);

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("volume", volume);
        values.put("permit", taken.entry().permitReference());
        values.put("entry", taken.entry().reference());
        values.put("left", taken.entry().remainingAfterM3());
        addEvent(id, "RECORDED", me, null, null, new Quota("felledTrees.quota.taken", values), entryId);

        Map<String, Object> audited = new LinkedHashMap<>();
        audited.put("tree", tree.tag());
        audited.put("fellingDate", in.fellingDate().toString());
        audited.put("volumeM3", volume);
        audited.put("logCount", in.logCount());
        audited.put("quotaEntry", taken.entry().reference());
        audit.record("CREATE", TABLE, id, null, audited);
        return get(id);
    }

    /**
     * Correct a record with a reason (BR-09: the history keeps the old values). The tree and lot stay the same: to change
     * them, void the record and record the right tree. A bigger volume takes the extra from the permit quota.
     */
    @Transactional
    public FelledTreeView correct(Long id, FelledTreeInput in) {
        String reason = requireReason(in.reason());
        Long me = CurrentUser.idOrNull();
        Current c = lock(id);
        if (in.version() != null && in.version() != c.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "Someone else changed this record. Reload it and try again.");
        }
        if (!in.fellingDate().equals(c.fellingDate())) {
            EntryDeadlineRule.check(in.fellingDate(), CompanyClock.today(), settings.entryDeadlineDays());   // BR-10
        }
        Long teamId = teamId(in.teamId());
        Long coordinatorId = coordinatorId(in.coordinator());
        BigDecimal volume = volume(in);
        BigDecimal before = c.volume() == null ? BigDecimal.ZERO : c.volume();
        BigDecimal extra = volume.subtract(before);

        Quota note = null;
        Long entryId = null;
        if (extra.signum() > 0) {
            if (c.permitId() == null) {
                throw new ApiException(FelledTreeErrorCode.NO_PERMIT, "This record has no felling permit to take the extra volume from");
            }
            RecordFellingResponse taken = quota.record(new FellingEntryInput(String.valueOf(c.permitId()), in.fellingDate(), c.species(),
                    in.logCount(), extra, null));
            entryId = Long.valueOf(taken.entry().id());
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("volume", extra);
            values.put("entry", taken.entry().reference());
            values.put("left", taken.entry().remainingAfterM3());
            note = new Quota("felledTrees.quota.extra", values);
        } else if (extra.signum() < 0) {
            note = new Quota("felledTrees.quota.notReturned", Map.of("volume", extra.negate()));
        }

        String team = jdbc.queryForObject("SELECT team_code FROM felling.teams WHERE id = :id", new MapSqlParameterSource("id", teamId),
                String.class);
        String coordinator = jdbc.queryForObject("SELECT full_name FROM auth.users WHERE id = :id",
                new MapSqlParameterSource("id", coordinatorId), String.class);
        List<Change> changes = new ArrayList<>();
        change(changes, "felledTrees.field.fellingDate", c.fellingDate(), in.fellingDate());
        change(changes, "felledTrees.field.team", c.teamCode(), team);
        change(changes, "felledTrees.field.coordinator", c.coordinator(), coordinator);
        change(changes, "felledTrees.field.length", c.length(), in.actualLength());
        change(changes, "felledTrees.field.diameter", c.diameter(), in.actualDiameter());
        change(changes, "felledTrees.field.logs", c.logCount(), in.logCount());
        change(changes, "felledTrees.field.remarks", c.remarks(), clean(in.remarks()));

        jdbc.update("""
                UPDATE felling.felled_trees SET felled_on = :date, team_id = :team, coordinator_id = :coordinator, actual_length_m = :length,
                       actual_diameter_cm = :diameter, total_volume_m3 = :volume, log_count = :logs, remarks = :remarks,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id
                """, new MapSqlParameterSource("date", in.fellingDate()).addValue("team", teamId).addValue("coordinator", coordinatorId)
                .addValue("length", in.actualLength()).addValue("diameter", in.actualDiameter()).addValue("volume", volume)
                .addValue("logs", in.logCount()).addValue("remarks", clean(in.remarks())).addValue("me", me, Types.BIGINT)
                .addValue("id", id));
        addEvent(id, "CORRECTED", me, reason, changes, note, entryId);
        audit.record("UPDATE", TABLE, id, Map.of("volumeM3", before), Map.of("volumeM3", volume, "reason", reason));
        return get(id);
    }

    /** Void a record made by mistake (BR-09: it stays). The tree can be felled again; its logs must be voided first. */
    @Transactional
    public FelledTreeView voidRecord(Long id, String reasonText) {
        String reason = requireReason(reasonText);
        Long me = CurrentUser.idOrNull();
        Current c = lock(id);
        Long liveLogs = jdbc.queryForObject("SELECT count(*) FROM felling.logs WHERE felled_tree_id = :id AND status <> 'VOIDED'",
                new MapSqlParameterSource("id", id), Long.class);
        if (liveLogs != null && liveLogs > 0) {
            throw new ApiException(FelledTreeErrorCode.HAS_LOGS, "This tree has " + liveLogs + " log(s) tagged. Void its logs first.");
        }
        jdbc.update("""
                UPDATE felling.felled_trees SET status = 'VOIDED', void_reason = :reason, voided_by = :me, voided_at = now(),
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id
                """, new MapSqlParameterSource("reason", reason).addValue("me", me, Types.BIGINT).addValue("id", id));
        if (c.treeId() != null) {
            setTreeStatus(c.treeId(), "FELLED", "APPROVED", "FELLED", "ASSIGNED", me);
        }
        addEvent(id, "VOIDED", me, reason, null, new Quota("felledTrees.quota.notReturned",
                Map.of("volume", c.volume() == null ? BigDecimal.ZERO : c.volume())), null);
        audit.record("VOID", TABLE, id, Map.of("status", c.status()), Map.of("status", "VOIDED", "reason", reason));
        return get(id);
    }

    /** FR-17: the logs of this tree are tagged, PENDING_LOGS -> LOGGED. Anything else is left as it is. */
    @Transactional
    public void markLogged(Long id) {
        moveLogStatus(id, "PENDING_LOGS", "LOGGED", true);
    }

    /** FR-17: every log of this tree was voided, LOGGED -> PENDING_LOGS so its logs can be tagged again. */
    @Transactional
    public void markPendingLogs(Long id) {
        moveLogStatus(id, "LOGGED", "PENDING_LOGS", false);
    }

    private void moveLogStatus(Long id, String from, String to, boolean event) {
        Long me = CurrentUser.idOrNull();
        int changed = jdbc.update("""
                UPDATE felling.felled_trees SET status = :to, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id AND status = :from
                """, new MapSqlParameterSource("to", to).addValue("from", from).addValue("me", me, Types.BIGINT).addValue("id", id));
        if (changed > 0 && event) {
            addEvent(id, "LOGGED", me, null, null, null, null);
        }
    }

    // ---- checks and look-ups ------------------------------------------------------------------------------------

    private record TreeRow(Long id, String tag, Long lotId, String status, boolean protectedTree, Long speciesId, String species) {
    }

    private TreeRow lockTree(String treeRecordId) {
        Long id = parseId(treeRecordId);
        List<TreeRow> rows = id == null ? List.of() : jdbc.query("""
                SELECT t.id, t.tag_no, t.lot_id, t.status, t.is_protected, t.species_id, sp.common_name
                  FROM site.trees t LEFT JOIN admin.species sp ON sp.id = t.species_id
                 WHERE t.id = :id FOR UPDATE OF t
                """, new MapSqlParameterSource("id", id), (rs, i) -> new TreeRow(rs.getLong("id"), rs.getString("tag_no"),
                rs.getLong("lot_id"), rs.getString("status"), rs.getBoolean("is_protected"), rs.getObject("species_id", Long.class),
                rs.getString("common_name")));
        if (rows.isEmpty()) {
            throw new ApiException(FelledTreeErrorCode.TREE_NOT_FOUND, "This tree is not in the tree survey", Map.of("field", "treeRecordId"));
        }
        return rows.get(0);
    }

    /** The chosen work order, if any: it must exist, be PLANNED or IN_PROGRESS and be for the tree's lot. */
    private WorkOrderRef workOrder(String workOrderId, Long lotId) {
        if (!has(workOrderId)) {
            return null;
        }
        Long id = parseId(workOrderId);
        WorkOrderRef ref = (id == null ? Optional.<WorkOrderRef>empty() : workOrders.ref(id)).orElseThrow(() -> new ApiException(
                FelledTreeErrorCode.UNKNOWN_WORK_ORDER, "Work order " + workOrderId.trim() + " does not exist", Map.of("field", "workOrderId")));
        if (!OPEN_WORK_ORDER.contains(ref.status())) {
            throw new ApiException(FelledTreeErrorCode.WORK_ORDER_CLOSED, "Work order " + ref.workOrderId() + " is "
                    + ref.status().toLowerCase(Locale.ROOT), Map.of("field", "workOrderId"));
        }
        if (ref.lotId() != null && !ref.lotId().equals(lotId)) {
            throw new ApiException(FelledTreeErrorCode.WORK_ORDER_CLOSED, "Work order " + ref.workOrderId() + " is for another lot",
                    Map.of("field", "workOrderId"));
        }
        return ref;
    }

    /** The lot's current felling permit (as FR-10 / FR-15): the newest one not rejected, preferring one in use. */
    private Long lotPermit(Long lotId) {
        return jdbc.query("""
                SELECT p.id FROM licence.permit_lots pl JOIN licence.felling_permits p ON p.id = pl.permit_id
                 WHERE pl.lot_id = :lot AND p.status <> 'REJECTED'
                 ORDER BY (p.status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'DRAFT')) DESC, p.valid_from DESC NULLS LAST, p.id DESC LIMIT 1
                """, new MapSqlParameterSource("lot", lotId), (rs, i) -> rs.getLong("id")).stream().findFirst().orElse(null);
    }

    /** A team by its code (as GET /felling/teams gives it) or its number. */
    private Long teamId(String team) {
        return jdbc.query("SELECT id FROM felling.teams WHERE upper(team_code) = upper(:k) OR CAST(id AS text) = :k ORDER BY id LIMIT 1",
                new MapSqlParameterSource("k", team.trim()), (rs, i) -> rs.getLong("id")).stream().findFirst()
                .orElseThrow(() -> new ApiException(FelledTreeErrorCode.UNKNOWN_TEAM, "No felling team " + team.trim(), Map.of("field", "teamId")));
    }

    /** An active user by full name (as GET /felling/coordinators gives it). */
    private Long coordinatorId(String name) {
        return jdbc.query("SELECT id FROM auth.users WHERE lower(full_name) = lower(:n) AND status = 'ACTIVE' ORDER BY id LIMIT 1",
                new MapSqlParameterSource("n", name.trim()), (rs, i) -> rs.getLong("id")).stream().findFirst()
                .orElseThrow(() -> new ApiException(FelledTreeErrorCode.UNKNOWN_COORDINATOR, "No active user is called " + name.trim(),
                        Map.of("field", "coordinator")));
    }

    /** The tree and its work order line move together: FELLED on record, back to APPROVED / ASSIGNED on void. */
    private void setTreeStatus(Long treeId, String from, String to, String lineFrom, String lineTo, Long me) {
        MapSqlParameterSource p = new MapSqlParameterSource("tree", treeId).addValue("me", me, Types.BIGINT);
        jdbc.update("UPDATE site.trees SET status = :to, version = version + 1, updated_at = now(), updated_by = :me WHERE id = :tree AND status = :from",
                new MapSqlParameterSource(p.getValues()).addValue("from", from).addValue("to", to));
        jdbc.update("""
                UPDATE felling.work_order_trees SET status = :to, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE tree_id = :tree AND status = :from
                """, new MapSqlParameterSource(p.getValues()).addValue("from", lineFrom).addValue("to", lineTo));
    }

    private record Current(Long id, String status, Long treeId, Long permitId, String species, LocalDate fellingDate, String teamCode,
            String coordinator, BigDecimal length, BigDecimal diameter, BigDecimal volume, Integer logCount, String remarks, long version) {
    }

    /** The record, locked; 404 when missing and 409 VOIDED when voided. */
    private Current lock(Long id) {
        List<Long> locked = jdbc.queryForList("SELECT id FROM felling.felled_trees WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", id), Long.class);
        if (locked.isEmpty()) {
            throw notFound(id);
        }
        Current c = jdbc.queryForObject("""
                SELECT ft.id, ft.status, ft.tree_id, COALESCE(ft.permit_id, wo.permit_id) AS permit_id, sp.common_name, ft.felled_on,
                       tm.team_code, COALESCE(cu.full_name, wo.coordinator) AS coordinator, ft.actual_length_m, ft.actual_diameter_cm,
                       ft.total_volume_m3, ft.log_count, ft.remarks, ft.version
                """ + FROM + " WHERE ft.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> new Current(rs.getLong("id"),
                rs.getString("status"), rs.getObject("tree_id", Long.class), rs.getObject("permit_id", Long.class), rs.getString("common_name"),
                rs.getObject("felled_on", LocalDate.class), rs.getString("team_code"), rs.getString("coordinator"),
                rs.getBigDecimal("actual_length_m"), rs.getBigDecimal("actual_diameter_cm"), rs.getBigDecimal("total_volume_m3"),
                rs.getObject("log_count", Integer.class), rs.getString("remarks"), rs.getLong("version")));
        if ("VOIDED".equals(c.status())) {
            throw new ApiException(FelledTreeErrorCode.VOIDED, "A voided record can't be changed");
        }
        return c;
    }

    private static BigDecimal volume(FelledTreeInput in) {
        return VolumeCalculator.volumeM3(VolumeCalculator.Formula.HUBER, in.actualLength(), null, in.actualDiameter(), null,
                VolumeCalculator.DEFAULT_SCALE);
    }

    private static String requireReason(String reason) {
        String r = reason == null ? "" : reason.trim();
        if (r.length() < REASON_MIN) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason"));
        }
        return r;
    }

    private static void change(List<Change> changes, String key, Object before, Object after) {
        String from = text(before);
        String to = text(after);
        if (!from.equals(to)) {
            changes.add(new Change(key, from.isEmpty() ? "-" : from, to.isEmpty() ? "-" : to));
        }
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        return value instanceof BigDecimal d ? d.stripTrailingZeros().toPlainString() : value.toString().trim();
    }

    // ---- history ------------------------------------------------------------------------------------------------

    private void addEvent(Long id, String action, Long by, String note, List<Change> changes, Quota quotaNote, Long entryId) {
        jdbc.update("""
                INSERT INTO felling.felled_tree_events (felled_tree_id, action, by_user, note, changes, quota, felling_entry_id)
                VALUES (:id, :action, :by, :note, CAST(:changes AS jsonb), CAST(:quota AS jsonb), :entry)
                """, new MapSqlParameterSource("id", id).addValue("action", action).addValue("by", by, Types.BIGINT).addValue("note", note)
                .addValue("changes", changes == null || changes.isEmpty() ? null : write(changes), Types.VARCHAR)
                .addValue("quota", quotaNote == null ? null : write(quotaNote), Types.VARCHAR).addValue("entry", entryId, Types.BIGINT));
    }

    private record Row(Long id, String recordNo, LocalDate fellingDate, Long workOrderId, String workOrderRef, Long lotId, String siteLot,
            String permit, Long treeId, String treeTag, String species, String teamCode, String teamName, String coordinator,
            BigDecimal length, BigDecimal diameter, BigDecimal volume, Integer logCount, String remarks, String status, String recordedBy,
            Instant recordedAt, long version) {
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("record_no"), rs.getObject("felled_on", LocalDate.class),
                rs.getObject("work_order_id", Long.class), rs.getString("wo_no"), rs.getObject("lot_id", Long.class), rs.getString("site_lot"),
                rs.getString("permit_no"), rs.getObject("tree_id", Long.class), rs.getString("tag_no"), rs.getString("species"),
                rs.getString("team_code"), rs.getString("team_name"), rs.getString("coordinator"), rs.getBigDecimal("actual_length_m"),
                rs.getBigDecimal("actual_diameter_cm"), rs.getBigDecimal("total_volume_m3"), rs.getObject("log_count", Integer.class),
                rs.getString("remarks"), rs.getString("status"), rs.getString("recorded_by"), rs.getTimestamp("created_at").toInstant(),
                rs.getLong("version"));
    }

    private record EventRow(Long treeId, Event event, String entryRef) {
    }

    /** The views of these rows with their history and quota entries, read in one query. */
    private List<FelledTreeView> withHistory(List<Row> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        List<EventRow> events = jdbc.query("""
                SELECT e.felled_tree_id, e.action, u.full_name, e.at, e.note, e.changes::text AS changes, e.quota::text AS quota, fe.reference
                  FROM felling.felled_tree_events e
                  LEFT JOIN auth.users u ON u.id = e.by_user
                  LEFT JOIN licence.felling_entries fe ON fe.id = e.felling_entry_id
                 WHERE e.felled_tree_id IN (:ids) ORDER BY e.id
                """, new MapSqlParameterSource("ids", rows.stream().map(Row::id).toList()), (rs, i) -> new EventRow(rs.getLong("felled_tree_id"),
                new Event(rs.getString("action"), name(rs.getString("full_name")), rs.getTimestamp("at").toInstant(), rs.getString("note"),
                        rs.getString("changes") == null ? null : read(rs.getString("changes"), CHANGES),
                        rs.getString("quota") == null ? null : read(rs.getString("quota"), new TypeReference<Quota>() { })),
                rs.getString("reference")));
        List<FelledTreeView> views = new ArrayList<>();
        for (Row r : rows) {
            List<EventRow> mine = events.stream().filter(e -> e.treeId().equals(r.id())).toList();
            List<Event> history = new ArrayList<>(mine.stream().map(EventRow::event).toList());
            if (history.isEmpty()) {
                // Recorded before the history was kept (or by FR-19 field capture).
                history.add(new Event("RECORDED", name(r.recordedBy()), r.recordedAt(), null, null, null));
            }
            List<String> refs = mine.stream().map(EventRow::entryRef).filter(Objects::nonNull).toList();
            String year = r.fellingDate() == null ? String.valueOf(r.recordedAt().atZone(CompanyClock.ZONE).getYear())
                    : String.valueOf(r.fellingDate().getYear());
            views.add(new FelledTreeView(String.valueOf(r.id()), r.recordNo() != null ? r.recordNo()
                    : "FT-" + year + "-" + String.format("%06d", r.id()), r.fellingDate(),
                    r.workOrderId() == null ? null : String.valueOf(r.workOrderId()), r.workOrderRef(),
                    r.lotId() == null ? "" : String.valueOf(r.lotId()), nz(r.siteLot()), nz(r.permit()),
                    r.treeId() == null ? "" : String.valueOf(r.treeId()), nz(r.treeTag()), nz(r.species()), nz(r.teamCode()), nz(r.teamName()),
                    nz(r.coordinator()), r.length(), r.diameter(), r.volume(), r.logCount() == null ? 0 : r.logCount(), nz(r.remarks()),
                    r.status(), refs, name(r.recordedBy()), r.recordedAt(), history, r.version()));
        }
        return views;
    }

    // ---- small helpers ------------------------------------------------------------------------------------------

    private static String orderBy(String sort) {
        if (has(sort)) {
            String[] parts = sort.split(",");
            String column = SORTS.get(parts[0].trim());
            if (column != null) {
                boolean asc = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim());
                return column + (asc ? " ASC" : " DESC") + " NULLS LAST, ft.id " + (asc ? "ASC" : "DESC");
            }
        }
        return "ft.felled_on DESC NULLS LAST, ft.id DESC";
    }

    private static void addIdFilter(List<String> where, MapSqlParameterSource p, String value, String column, String name) {
        if (has(value)) {
            Long id = parseId(value);
            where.add(id == null ? "false" : column + " = :" + name);
            p.addValue(name, id);
        }
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not write the felled tree history", ex);
        }
    }

    private <T> T read(String value, TypeReference<T> type) {
        try {
            return json.readValue(value, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not read the felled tree history", ex);
        }
    }

    private static ApiException notFound(Long id) {
        return new ApiException(FelledTreeErrorCode.NOT_FOUND, "Felled tree record " + id + " was not found");
    }

    private static Long parseId(String value) {
        try {
            return value == null ? null : Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }

    private static String clean(String value) {
        return has(value) ? value.trim() : null;
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    private static String name(String value) {
        return value == null ? "System" : value;
    }
}
