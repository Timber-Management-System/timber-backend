package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.inventory.fr30_stock_by_location.service.StockLineService;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.LedgerEntryView;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.RecordMovementInput;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.TransferInput;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-31: the movements page. Receipts and issues post at once, transfers go through the transfer service, adjustments
 * and scrap wait for approval (BR-07). An issue that would take more than is free is logged as BLOCKED (BR-05).
 */
@Service
public class StockLedgerService {

    /** Ledger rows, plus the adjustments that are still waiting for a decision or were rejected. */
    private static final String ENTRIES = """
            SELECT * FROM (
                SELECT 'M' || m.id AS key, m.movement_no AS number, m.item_id, i.item_code,
                       CASE m.type WHEN 'RECEIPT' THEN 'RECEIVE' WHEN 'DISPATCH' THEN 'ISSUE' ELSE m.type END AS type,
                       fl.name AS from_location, tl.name AS to_location, m.quantity_m3, m.direction,
                       COALESCE(u.full_name, '') AS user_name, COALESCE(m.posted_at, m.created_at) AS at, m.reason,
                       m.reference_no, m.status, NULL::bigint AS adjustment_id, NULL::bigint AS version
                  FROM inventory.stock_movements m
                  JOIN inventory.stock_items i ON i.id = m.item_id
                  LEFT JOIN inventory.locations fl ON fl.id = m.from_location_id
                  LEFT JOIN inventory.locations tl ON tl.id = m.to_location_id
                  LEFT JOIN auth.users u ON u.id = m.created_by
                 WHERE m.type IS DISTINCT FROM 'TRANSFER' OR m.direction = -1
                UNION ALL
                SELECT 'A' || a.id, a.adjustment_no, a.item_id, i.item_code,
                       CASE WHEN a.type IN ('DAMAGE_SCRAP', 'DAMAGE_WRITE_OFF') THEN 'SCRAP' ELSE 'ADJUST' END,
                       l.name, NULL, abs(a.quantity_m3), sign(a.quantity_m3)::smallint,
                       COALESCE(u.full_name, ''), a.created_at, a.note, NULL,
                       CASE a.status WHEN 'REJECTED' THEN 'REJECTED' ELSE 'PENDING' END, a.id, a.version
                  FROM inventory.stock_adjustments a
                  JOIN inventory.stock_items i ON i.id = a.item_id
                  LEFT JOIN inventory.locations l ON l.id = i.location_id
                  LEFT JOIN auth.users u ON u.id = a.created_by
                 WHERE a.status <> 'APPROVED'
            ) e
            """;

    private static final RowMapper<LedgerEntryView> ENTRY = (rs, i) -> {
        Timestamp at = rs.getTimestamp("at");
        return new LedgerEntryView(rs.getString("key"), rs.getString("number"), rs.getLong("item_id"),
                rs.getString("item_code"), rs.getString("type"), rs.getString("from_location"),
                rs.getString("to_location"), rs.getBigDecimal("quantity_m3"), rs.getObject("direction") == null ? null
                        : rs.getInt("direction"),
                rs.getString("user_name"), at == null ? null : at.toInstant(), rs.getString("reason"),
                rs.getString("reference_no"), rs.getString("status"), rs.getObject("adjustment_id", Long.class),
                rs.getObject("version", Long.class));
    };

    private final JdbcTemplate jdbc;
    private final StockPosting posting;
    private final StockMovementsExtrasService transfers;
    private final StockAdjustmentService adjustments;
    private final StockLineService lines;
    private final AuditService audit;

    public StockLedgerService(JdbcTemplate jdbc, StockPosting posting, StockMovementsExtrasService transfers,
            StockAdjustmentService adjustments, StockLineService lines, AuditService audit) {
        this.jdbc = jdbc;
        this.posting = posting;
        this.transfers = transfers;
        this.adjustments = adjustments;
        this.lines = lines;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryView> entries() {
        return jdbc.query(ENTRIES + " ORDER BY e.at DESC NULLS LAST, e.number DESC LIMIT 500", ENTRY);
    }

    @Transactional
    public LedgerEntryView record(RecordMovementInput in) {
        StockPosting.Line line = posting.lock(in.itemId());
        BigDecimal quantity = in.quantityM3();
        String reason = in.reason() == null ? "" : in.reason().trim();
        String reference = in.reference() == null || in.reference().isBlank() ? null : in.reference().trim();
        String type = in.type();
        boolean decrease = type.equals("SCRAP") || (type.equals("ADJUST") && "decrease".equals(in.direction()));
        boolean takes = decrease || type.equals("ISSUE") || type.equals("TRANSFER");

        if (takes && quantity.compareTo(StockAvailabilityRule.available(line.onHand(), line.reserved())) > 0) {
            long id = posting.record(line, type, -1, quantity, reason, reference, "BLOCKED");
            audit.record("BLOCKED", "inventory.stock_movements", id, null, in);
            return entry("M" + id);
        }
        return switch (type) {
            case "RECEIVE", "ISSUE" -> {
                int direction = type.equals("RECEIVE") ? 1 : -1;
                posting.change(line.id(), direction > 0 ? quantity : quantity.negate());
                long id = posting.record(line, type, direction, quantity, reason, reference, "POSTED");
                audit.record(type, "inventory.stock_movements", id, null, in);
                yield entry("M" + id);
            }
            case "TRANSFER" -> {
                if (in.toLocation() == null || in.toLocation().isBlank()) {
                    throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Choose the destination location.");
                }
                String why = reason.isEmpty() ? "Transfer" : reason;
                String number = transfers.transfer(new TransferInput(line.id(), lines.location(in.toLocation()), quantity,
                        reference == null ? why : why + " (" + reference + ")")).outMovementNo();
                yield jdbc.queryForObject(ENTRIES + " WHERE e.number = ?", ENTRY, number);
            }
            default -> {
                if (reason.isEmpty()) {
                    throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A reason is required.");
                }
                long id = adjustments.create(new StockAdjustmentRequest(line.id(),
                        type.equals("SCRAP") ? "DAMAGE_SCRAP" : "COUNT_CORRECTION",
                        decrease ? quantity.negate() : quantity, null, reason, null, null)).id();
                yield entry("A" + id);
            }
        };
    }

    private LedgerEntryView entry(String key) {
        return jdbc.queryForObject(ENTRIES + " WHERE e.key = ?", ENTRY, key);
    }
}
