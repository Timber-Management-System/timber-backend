package lk.timbertrack.felling.fr17_log_tags.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeRecordService;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogPieceInput;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogTagView;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogTagView.Change;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogTagView.Event;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TagLogsRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-17 Log IDs and QR tags as the page uses them. Tagging the logs of a felled tree is one transaction:
 * <ol>
 *   <li>the FR-16 record exists, is not voided and has no live logs yet;</li>
 *   <li>every log gets the next unique log ID (BR-03) and is linked to the tree and its permit;</li>
 *   <li>the FR-16 record moves to LOGGED.</li>
 * </ol>
 * Nothing is deleted (BR-09): a wrong size is corrected with a reason, a wrong log is voided (its ID is never reused).
 * Once a log has moved on (in transit, received, processed) it is changed by those modules, not here (409 MOVED).
 * When the last live log of a tree is voided, the tree goes back to PENDING_LOGS so it can be tagged again.
 */
@Service
public class LogTagService {

    public static final String TABLE = "felling.logs";
    static final int REASON_MIN = 10;
    private static final BigDecimal PI = BigDecimal.valueOf(Math.PI);
    private static final TypeReference<List<Change>> CHANGES = new TypeReference<>() { };

    private static final String FROM = """
              FROM felling.logs l
              LEFT JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
              LEFT JOIN site.trees t ON t.id = ft.tree_id
              LEFT JOIN site.lots lo ON lo.id = COALESCE(ft.lot_id, t.lot_id)
              LEFT JOIN site.sites s ON s.id = lo.site_id
              LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
              LEFT JOIN licence.felling_permits p ON p.id = COALESCE(ft.permit_id, wo.permit_id)
              LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id, t.species_id)
              LEFT JOIN auth.users cu ON cu.id = l.created_by
            """;

    private static final String COLUMNS = """
            SELECT l.id, l.log_no, l.felled_tree_id, ft.record_no, EXTRACT(YEAR FROM COALESCE(ft.felled_on, ft.created_at::date)) AS ft_year,
                   t.tag_no, sp.common_name AS species, p.permit_no, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_lot,
                   l.sequence_no, COALESCE(l.of_logs, (SELECT count(*) FROM felling.logs x WHERE x.felled_tree_id = l.felled_tree_id
                                                         AND x.status <> 'VOIDED')) AS of_logs,
                   l.length_m, COALESCE(l.mid_diameter_cm, round(l.mid_girth_cm / CAST(pi() AS numeric), 1)) AS diameter, l.volume_m3, l.remarks, l.status,
                   l.print_count, l.last_printed_at, cu.full_name AS created_by, l.created_at, l.version
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final FelledTreeRecordService felledTrees;
    private final ObjectMapper json;

    public LogTagService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references,
            FelledTreeRecordService felledTrees, ObjectMapper json) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.felledTrees = felledTrees;
        this.json = json;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Newest log first. Filters: q (log ID, tree, species, permit, felled record), status (ACTIVE / VOIDED), felledRecordId. */
    @Transactional(readOnly = true)
    public PageResponse<LogTagView> list(PageQuery page, Map<String, String> params) {
        List<String> where = new ArrayList<>();
        where.add("true");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(page.q())) {
            where.add("(l.log_no ILIKE :q OR t.tag_no ILIKE :q OR sp.common_name ILIKE :q OR p.permit_no ILIKE :q OR ft.record_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        String status = params.get("status");
        if (has(status)) {
            where.add("VOIDED".equalsIgnoreCase(status.trim()) ? "l.status = 'VOIDED'" : "ACTIVE".equalsIgnoreCase(status.trim())
                    ? "l.status <> 'VOIDED'" : "l.status = :status");
            p.addValue("status", status.trim().toUpperCase(Locale.ROOT));
        }
        if (has(params.get("felledRecordId"))) {
            Long id = parseId(params.get("felledRecordId"));
            where.add(id == null ? "false" : "l.felled_tree_id = :ft");
            p.addValue("ft", id);
        }
        String condition = String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) " + FROM + " WHERE " + condition, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + FROM + " WHERE " + condition + " ORDER BY l.id DESC LIMIT :limit OFFSET :offset", p,
                (rs, i) -> row(rs));
        return new PageResponse<>(views(rows), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public LogTagView get(Long id) {
        List<LogTagView> found = views(rows("l.id = :id", new MapSqlParameterSource("id", id)));
        if (found.isEmpty()) {
            throw notFound(id);
        }
        return found.get(0);
    }

    // ---- tagging ------------------------------------------------------------------------------------------------

    @Transactional
    public List<LogTagView> tag(Long felledTreeId, TagLogsRequest request) {
        Long me = CurrentUser.idOrNull();
        List<Map<String, Object>> found = jdbc.queryForList("""
                SELECT ft.status, COALESCE(ft.permit_id, wo.permit_id) AS permit_id, COALESCE(ft.species_id, t.species_id) AS species_id
                  FROM felling.felled_trees ft
                  LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                 WHERE ft.id = :id FOR UPDATE OF ft
                """, new MapSqlParameterSource("id", felledTreeId));
        if (found.isEmpty()) {
            throw new ApiException(LogTagErrorCode.NOT_FOUND, "Felled tree record " + felledTreeId + " was not found");
        }
        Map<String, Object> tree = found.get(0);
        if ("VOIDED".equals(tree.get("status"))) {
            throw new ApiException(LogTagErrorCode.TREE_VOIDED, "This felled tree record was voided");
        }
        Long live = jdbc.queryForObject("SELECT count(*) FROM felling.logs WHERE felled_tree_id = :id AND status <> 'VOIDED'",
                new MapSqlParameterSource("id", felledTreeId), Long.class);
        if (live != null && live > 0) {
            throw new ApiException(LogTagErrorCode.ALREADY_TAGGED, "The logs of this tree are already tagged");
        }
        if (tree.get("permit_id") == null) {
            // BR-03: every log leads back to a felled tree and its felling permit.
            throw new ApiException(LogTagErrorCode.NOT_TRACEABLE, "BR-03: the felled tree has no felling permit");
        }
        String remarks = clean(request.remarks());
        int of = request.pieces().size();
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < of; i++) {
            LogPieceInput piece = request.pieces().get(i);
            Long id = jdbc.queryForObject("""
                    INSERT INTO felling.logs (log_no, felled_tree_id, species_id, length_m, mid_diameter_cm, mid_girth_cm, volume_m3,
                                              sequence_no, of_logs, remarks, status, created_by, updated_by)
                    VALUES (:no, :ft, :species, :length, :diameter, :girth, :volume, :seq, :of, :remarks, 'ACTIVE', :me, :me) RETURNING id
                    """, new MapSqlParameterSource("no", references.next("LOG")).addValue("ft", felledTreeId)
                    .addValue("species", tree.get("species_id"), Types.BIGINT).addValue("length", piece.length())
                    .addValue("diameter", piece.diameter()).addValue("girth", girth(piece.diameter())).addValue("volume", volume(piece))
                    .addValue("seq", i + 1).addValue("of", of).addValue("remarks", remarks).addValue("me", me, Types.BIGINT), Long.class);
            addEvent(id, "TAGGED", me, null, null);
            ids.add(id);
        }
        felledTrees.markLogged(felledTreeId);
        audit.record("CREATE", TABLE, felledTreeId, null, Map.of("felledTree", felledTreeId, "logs", of));
        return views(rows("l.id IN (:ids)", new MapSqlParameterSource("ids", ids))).stream()
                .sorted((a, b) -> Integer.compare(a.sequence() == null ? 0 : a.sequence(), b.sequence() == null ? 0 : b.sequence())).toList();
    }

    /** The QR tags of these logs were printed: the count goes up by one each. Unknown ids are skipped. */
    @Transactional
    public void printed(List<String> ids) {
        Long me = CurrentUser.idOrNull();
        List<Long> known = ids.stream().map(LogTagService::parseId).filter(Objects::nonNull).distinct().toList();
        if (known.isEmpty()) {
            return;
        }
        List<Long> updated = jdbc.queryForList("""
                UPDATE felling.logs SET print_count = print_count + 1, last_printed_at = now(), version = version + 1, updated_at = now(),
                       updated_by = :me
                 WHERE id IN (:ids) RETURNING id
                """, new MapSqlParameterSource("ids", known).addValue("me", me, Types.BIGINT), Long.class);
        for (Long id : updated) {
            addEvent(id, "PRINTED", me, null, null);
        }
    }

    /** Correct the size of a log, with a reason (BR-09: the history keeps the old values). */
    @Transactional
    public LogTagView correct(Long id, LogPieceInput piece) {
        String reason = requireReason(piece.reason());
        Long me = CurrentUser.idOrNull();
        Row current = lockOpen(id);
        List<Change> changes = new ArrayList<>();
        change(changes, "logTags.field.length", current.length(), piece.length());
        change(changes, "logTags.field.diameter", current.diameter(), piece.diameter());
        jdbc.update("""
                UPDATE felling.logs SET length_m = :length, mid_diameter_cm = :diameter, mid_girth_cm = :girth, volume_m3 = :volume,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id
                """, new MapSqlParameterSource("length", piece.length()).addValue("diameter", piece.diameter())
                .addValue("girth", girth(piece.diameter())).addValue("volume", volume(piece)).addValue("me", me, Types.BIGINT)
                .addValue("id", id));
        addEvent(id, "CORRECTED", me, reason, changes);
        audit.record("UPDATE", TABLE, id, Map.of("length", text(current.length()), "diameter", text(current.diameter())),
                Map.of("length", text(piece.length()), "diameter", text(piece.diameter()), "reason", reason));
        return get(id);
    }

    /** Void a log tagged by mistake (BR-09: it stays and its ID is never reused). */
    @Transactional
    public LogTagView voidLog(Long id, String reasonText) {
        String reason = requireReason(reasonText);
        Long me = CurrentUser.idOrNull();
        Row current = lockOpen(id);
        jdbc.update("""
                UPDATE felling.logs SET status = 'VOIDED', void_reason = :reason, voided_by = :me, voided_at = now(), version = version + 1,
                       updated_at = now(), updated_by = :me
                 WHERE id = :id
                """, new MapSqlParameterSource("reason", reason).addValue("me", me, Types.BIGINT).addValue("id", id));
        addEvent(id, "VOIDED", me, reason, null);
        Long live = jdbc.queryForObject("SELECT count(*) FROM felling.logs WHERE felled_tree_id = :ft AND status <> 'VOIDED'",
                new MapSqlParameterSource("ft", current.felledTreeId()), Long.class);
        if (live != null && live == 0) {
            felledTrees.markPendingLogs(current.felledTreeId());
        }
        audit.record("VOID", TABLE, id, Map.of("status", current.status()), Map.of("status", "VOIDED", "reason", reason));
        return get(id);
    }

    /** The log, locked: 404 when missing, 409 VOIDED when voided, 409 MOVED once it left the felling site. */
    private Row lockOpen(Long id) {
        if (jdbc.queryForList("SELECT id FROM felling.logs WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", id), Long.class)
                .isEmpty()) {
            throw notFound(id);
        }
        Row row = rows("l.id = :id", new MapSqlParameterSource("id", id)).get(0);
        if ("VOIDED".equals(row.status())) {
            throw new ApiException(LogTagErrorCode.VOIDED, "A voided log can't be changed");
        }
        if (!"ACTIVE".equals(row.status())) {
            throw new ApiException(LogTagErrorCode.MOVED, "Log " + row.logNo() + " is " + row.status().toLowerCase(Locale.ROOT).replace('_', ' ')
                    + " and can no longer be changed here");
        }
        return row;
    }

    // ---- rows and history ---------------------------------------------------------------------------------------

    private record Row(Long id, String logNo, Long felledTreeId, String recordNo, Integer year, String treeTag, String species,
            String permit, String siteLot, Integer sequence, Integer ofLogs, BigDecimal length, BigDecimal diameter, BigDecimal volume,
            String remarks, String status, int printCount, Instant lastPrintedAt, String createdBy, Instant createdAt, long version) {
    }

    private List<Row> rows(String condition, MapSqlParameterSource p) {
        return jdbc.query(COLUMNS + FROM + " WHERE " + condition, p, (rs, i) -> row(rs));
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("log_no"), rs.getObject("felled_tree_id", Long.class), rs.getString("record_no"),
                rs.getObject("ft_year") == null ? null : rs.getInt("ft_year"), rs.getString("tag_no"), rs.getString("species"),
                rs.getString("permit_no"), rs.getString("site_lot"), rs.getObject("sequence_no", Integer.class), rs.getInt("of_logs"),
                rs.getBigDecimal("length_m"), rs.getBigDecimal("diameter"), rs.getBigDecimal("volume_m3"), rs.getString("remarks"),
                rs.getString("status"), rs.getInt("print_count"),
                rs.getTimestamp("last_printed_at") == null ? null : rs.getTimestamp("last_printed_at").toInstant(),
                rs.getString("created_by"), rs.getTimestamp("created_at").toInstant(), rs.getLong("version"));
    }

    private record EventRow(Long logId, Event event) {
    }

    private List<LogTagView> views(List<Row> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        List<EventRow> events = jdbc.query("""
                SELECT e.log_id, e.action, u.full_name, e.at, e.note, e.changes::text AS changes
                  FROM felling.log_events e LEFT JOIN auth.users u ON u.id = e.by_user
                 WHERE e.log_id IN (:ids) ORDER BY e.id
                """, new MapSqlParameterSource("ids", rows.stream().map(Row::id).toList()), (rs, i) -> new EventRow(rs.getLong("log_id"),
                new Event(rs.getString("action"), name(rs.getString("full_name")), rs.getTimestamp("at").toInstant(), rs.getString("note"),
                        rs.getString("changes") == null ? null : read(rs.getString("changes")))));
        List<LogTagView> views = new ArrayList<>();
        for (Row r : rows) {
            List<Event> history = new ArrayList<>(events.stream().filter(e -> e.logId().equals(r.id())).map(EventRow::event).toList());
            if (history.isEmpty()) {
                // Tagged before the history was kept, or by FR-19 field capture.
                history.add(new Event("TAGGED", name(r.createdBy()), r.createdAt(), null, null));
            }
            String felledRef = r.recordNo() != null ? r.recordNo()
                    : r.felledTreeId() == null ? "" : "FT-" + (r.year() == null ? "" : r.year()) + "-" + String.format("%06d", r.felledTreeId());
            views.add(new LogTagView(String.valueOf(r.id()), r.logNo(), r.felledTreeId() == null ? "" : String.valueOf(r.felledTreeId()),
                    felledRef, nz(r.treeTag()), nz(r.species()), nz(r.permit()), nz(r.siteLot()), r.sequence() == null ? 1 : r.sequence(),
                    r.ofLogs() == null || r.ofLogs() == 0 ? 1 : r.ofLogs(), r.length(), r.diameter(), r.volume(), nz(r.remarks()),
                    "VOIDED".equals(r.status()) ? "VOIDED" : "ACTIVE", r.status(), r.printCount(), r.lastPrintedAt(), name(r.createdBy()),
                    r.createdAt(), history, r.version()));
        }
        return views;
    }

    private void addEvent(Long logId, String action, Long by, String note, List<Change> changes) {
        jdbc.update("""
                INSERT INTO felling.log_events (log_id, action, by_user, note, changes) VALUES (:id, :action, :by, :note, CAST(:changes AS jsonb))
                """, new MapSqlParameterSource("id", logId).addValue("action", action).addValue("by", by, Types.BIGINT).addValue("note", note)
                .addValue("changes", changes == null || changes.isEmpty() ? null : write(changes), Types.VARCHAR));
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    /** BR-13 Huber: pi x (d / 2)^2 x L. */
    private static BigDecimal volume(LogPieceInput piece) {
        return VolumeCalculator.volumeM3(VolumeCalculator.Formula.HUBER, piece.length(), null, piece.diameter(), null,
                VolumeCalculator.DEFAULT_SCALE);
    }

    /** The mid girth other modules read, from the mid diameter. */
    private static BigDecimal girth(BigDecimal diameter) {
        return diameter.multiply(PI).setScale(1, RoundingMode.HALF_UP);
    }

    private static String requireReason(String reason) {
        String r = reason == null ? "" : reason.trim();
        if (r.length() < REASON_MIN) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason"));
        }
        return r;
    }

    private static void change(List<Change> changes, String key, BigDecimal before, BigDecimal after) {
        String from = text(before);
        String to = text(after);
        if (!from.equals(to)) {
            changes.add(new Change(key, from.isEmpty() ? "-" : from, to));
        }
    }

    private static String text(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not write the log history", ex);
        }
    }

    private List<Change> read(String value) {
        try {
            return json.readValue(value, CHANGES);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not read the log history", ex);
        }
    }

    private static ApiException notFound(Long id) {
        return new ApiException(LogTagErrorCode.NOT_FOUND, "Log " + id + " was not found");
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
