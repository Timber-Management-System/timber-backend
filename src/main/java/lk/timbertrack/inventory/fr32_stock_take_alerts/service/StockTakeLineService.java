package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockAdjustmentService;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.ReconcileLineRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.RejectLineRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeLineResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeSessionOption;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stock take page works line by line: it lists the counted items of a session and lets an approver reconcile
 * (or send back) each line. Approving a line books its variance as a stock adjustment, like approving the whole
 * session does ({@link StockTakeService#approve}); a line reconciled here is skipped when the session is approved.
 */
@Service
public class StockTakeLineService {

    private static final String LINES = """
            SELECT c.id, c.session_id, s.session_no, i.item_code, i.size, i.grade, sp.common_name AS species,
                   loc.name AS location, c.system_m3, c.physical_m3, c.variance_m3, c.variance_pct,
                   COALESCE(c.min_threshold_m3, i.min_threshold_m3) AS min_m3, c.status, u.full_name AS counted_by,
                   c.counted_at, c.decision_reason, c.adjustment_id
              FROM inventory.stock_take_counts c
              JOIN inventory.stock_take_sessions s ON s.id = c.session_id
              LEFT JOIN inventory.stock_items i ON i.id = c.item_id
              LEFT JOIN admin.species sp ON sp.id = i.species_id
              LEFT JOIN inventory.locations loc ON loc.id = COALESCE(i.location_id, s.location_id)
              LEFT JOIN auth.users u ON u.id = c.counted_by
            """;

    private final JdbcTemplate jdbc;
    private final StockAdjustmentService adjustments;
    private final AuditService audit;

    public StockTakeLineService(JdbcTemplate jdbc, StockAdjustmentService adjustments, AuditService audit) {
        this.jdbc = jdbc;
        this.adjustments = adjustments;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StockTakeSessionOption> sessions() {
        return jdbc.query("""
                SELECT s.id, s.session_no, s.count_date, s.location_id, loc.name AS location, s.status,
                       (SELECT count(*) FROM inventory.stock_take_counts c WHERE c.session_id = s.id) AS lines
                  FROM inventory.stock_take_sessions s
                  LEFT JOIN inventory.locations loc ON loc.id = s.location_id
                 ORDER BY s.count_date DESC, s.id DESC
                 LIMIT 200
                """, (rs, n) -> new StockTakeSessionOption(String.valueOf(rs.getLong("id")), rs.getString("session_no"),
                rs.getObject("count_date", java.time.LocalDate.class), rs.getObject("location_id", Long.class),
                rs.getString("location"), rs.getString("status"), rs.getInt("lines")));
    }

    /** Lines of one session; without a session id, the newest session's lines. */
    @Transactional(readOnly = true)
    public List<StockTakeLineResponse> lines(Long sessionId) {
        Long id = sessionId;
        if (id == null) {
            List<Long> newest = jdbc.queryForList(
                    "SELECT id FROM inventory.stock_take_sessions ORDER BY count_date DESC, id DESC LIMIT 1", Long.class);
            if (newest.isEmpty()) {
                return List.of();
            }
            id = newest.get(0);
        }
        return jdbc.query(LINES + " WHERE c.session_id = ? ORDER BY c.id", this::mapLine, id);
    }

    @Transactional
    public StockTakeLineResponse approve(long id, ReconcileLineRequest body) {
        Map<String, Object> row = lockOpenLine(id);
        Long me = CurrentUser.idOrNull();
        // BR-07: whoever counted the item, or started the session, cannot approve the difference.
        MakerCheckerRule.check(asLong(row.get("counted_by")), me);
        MakerCheckerRule.check(asLong(row.get("created_by")), me);

        StockTakeLineResponse before = line(id);
        BigDecimal variance = (BigDecimal) row.get("variance_m3");
        Long adjustmentId = null;
        if (variance != null && variance.signum() != 0) {
            Long itemId = asLong(row.get("item_id"));
            if (itemId == null) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "This count has no stock item to adjust");
            }
            String note = "Stock take " + row.get("session_no") + " - " + body.auditNote().trim();
            adjustmentId = adjustments.create(new StockAdjustmentRequest(itemId, body.adjustmentType(), variance,
                    blankToNull(body.reasonCode()), note, null, null)).id();
        }
        BigDecimal physical = (BigDecimal) row.get("physical_m3");
        BigDecimal min = (BigDecimal) row.get("min_m3");
        String status = min != null && physical != null && physical.compareTo(min) < 0 ? "LOW_STOCK" : "MATCHED";
        jdbc.update("""
                UPDATE inventory.stock_take_counts
                   SET status = ?, decision_reason = ?, adjustment_id = COALESCE(?, adjustment_id),
                       version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, status, body.auditNote().trim(), adjustmentId, me, id);
        StockTakeLineResponse after = line(id);
        audit.record("RECONCILE", "inventory.stock_take_counts", id, before, after);
        return after;
    }

    @Transactional
    public StockTakeLineResponse reject(long id, RejectLineRequest body) {
        lockOpenLine(id);
        StockTakeLineResponse before = line(id);
        jdbc.update("""
                UPDATE inventory.stock_take_counts
                   SET status = 'PENDING_APPROVAL', decision_reason = ?, version = version + 1, updated_at = now(),
                       updated_by = ?
                 WHERE id = ?
                """, body.reason().trim(), CurrentUser.idOrNull(), id);
        StockTakeLineResponse after = line(id);
        audit.record("REJECT", "inventory.stock_take_counts", id, before, after);
        return after;
    }

    /** The line, locked; only a line still waiting for a decision, in a session that is not approved yet. */
    private Map<String, Object> lockOpenLine(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.id, c.item_id, c.variance_m3, c.physical_m3, c.status, c.counted_by, c.adjustment_id,
                       COALESCE(c.min_threshold_m3, i.min_threshold_m3) AS min_m3,
                       s.session_no, s.status AS session_status, COALESCE(s.started_by, s.created_by) AS created_by
                  FROM inventory.stock_take_counts c
                  JOIN inventory.stock_take_sessions s ON s.id = c.session_id
                  LEFT JOIN inventory.stock_items i ON i.id = c.item_id
                 WHERE c.id = ?
                 FOR UPDATE OF c
                """, id);
        if (rows.isEmpty()) {
            throw new NotFoundException("stock take line", id);
        }
        Map<String, Object> row = rows.get(0);
        if ("APPROVED".equals(row.get("session_status"))) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Stock take " + row.get("session_no") + " is already approved", Map.of("status", "APPROVED"));
        }
        String status = (String) row.get("status");
        if (row.get("adjustment_id") != null || !("VARIANCE".equals(status) || "PENDING_APPROVAL".equals(status))) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This line has no open difference to decide",
                    Map.of("status", status == null ? "" : status));
        }
        return row;
    }

    private StockTakeLineResponse line(long id) {
        return jdbc.query(LINES + " WHERE c.id = ?", this::mapLine, id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("stock take line", id));
    }

    private StockTakeLineResponse mapLine(ResultSet rs, int n) throws SQLException {
        String species = rs.getString("species");
        String size = rs.getString("size");
        String speciesAndSize = species == null ? size : size == null ? species : species + " " + size;
        Timestamp counted = rs.getTimestamp("counted_at");
        Long adjustment = rs.getObject("adjustment_id", Long.class);
        return new StockTakeLineResponse(String.valueOf(rs.getLong("id")), String.valueOf(rs.getLong("session_id")),
                rs.getString("session_no"), rs.getString("item_code"), speciesAndSize, rs.getString("grade"),
                rs.getString("location"), rs.getBigDecimal("system_m3"), rs.getBigDecimal("physical_m3"),
                rs.getBigDecimal("variance_m3"), rs.getBigDecimal("variance_pct"), rs.getBigDecimal("min_m3"),
                rs.getString("status"), rs.getString("counted_by"), counted == null ? null : counted.toInstant(),
                rs.getString("decision_reason"), adjustment == null ? null : String.valueOf(adjustment));
    }

    private static Long asLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
