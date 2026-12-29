package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.LogIntakeResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.service.LogReceiptService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts the logs of a confirmed receipt (FR-24) into yard stock. FR-24 records the physical check only; this step creates
 * one stock line per log, writes the RECEIVE movement and marks the log RECEIVED so FR-25 can process it. Running it
 * again adds nothing.
 */
@Service
public class LogIntakeService {

    private static final Set<String> RECEIVABLE = Set.of("ACTIVE", "IN_TRANSIT", "RECEIVED");

    private final LogReceiptService receipts;
    private final StockPosting posting;
    private final ReferenceGenerator references;
    private final AuditService audit;
    private final JdbcTemplate jdbc;

    public LogIntakeService(LogReceiptService receipts, StockPosting posting, ReferenceGenerator references,
            AuditService audit, JdbcTemplate jdbc) {
        this.receipts = receipts;
        this.posting = posting;
        this.references = references;
        this.audit = audit;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public LogIntakeResponse status(Long receiptId) {
        return response(receipts.confirmedReceipt(receiptId));
    }

    @Transactional
    public LogIntakeResponse post(Long receiptId) {
        LogReceiptService.ConfirmedReceipt confirmed = receipts.confirmedReceipt(receiptId);
        int added = 0;
        for (LogReceiptLineResponse line : confirmed.lines()) {
            if (stock(confirmed, line)) {
                added++;
            }
        }
        if (added > 0) {
            audit.record("LOG_INTAKE", "sawmill.log_receipts", receiptId, null, Map.of("logsAddedToStock", added));
        }
        return response(confirmed);
    }

    /** Adds one received log to stock. Returns false when the log is already there. */
    private boolean stock(LogReceiptService.ConfirmedReceipt confirmed, LogReceiptLineResponse line) {
        // The log row lock serialises two people posting the same receipt.
        Map<String, Object> log = jdbc.queryForMap(
                "SELECT log_no, species_id, length_m, grade, status FROM felling.logs WHERE id = ? FOR UPDATE",
                line.logId());
        if (jdbc.queryForObject("SELECT count(*) FROM inventory.stock_items WHERE log_id = ?", Integer.class,
                line.logId()) > 0) {
            return false;
        }
        if (!RECEIVABLE.contains(String.valueOf(log.get("status")))) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                    "Log " + log.get("log_no") + " is " + log.get("status") + " and cannot be added to stock.");
        }
        Long user = CurrentUser.idOrNull();
        Long yard = confirmed.receipt().yardLocationId();
        Long itemId = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, length_m, location_id, log_id,
                       on_hand_qty, status, created_by, updated_by)
                VALUES (?, 'LOG', ?, ?, ?, ?, ?, 1, 'AVAILABLE', ?, ?) RETURNING id
                """, Long.class, log.get("log_no"), log.get("species_id"),
                line.grade() != null ? line.grade() : log.get("grade"), log.get("length_m"), yard, line.logId(), user,
                user);
        posting.change(itemId, line.volumeM3());
        jdbc.update("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, to_location_id, quantity_m3, direction,
                       reason, reference_type, reference_id, reference_no, status, posted_at, posted_by, created_by,
                       updated_by)
                VALUES (?, ?, 'RECEIVE', ?, ?, 1, 'Log received into the yard', 'LOG_RECEIPT', ?, ?, 'POSTED', now(),
                       ?, ?, ?)
                """, references.next("MV"), itemId, yard, line.volumeM3(), confirmed.receipt().id(),
                confirmed.receipt().receiptNo(), user, user, user);
        jdbc.update("""
                UPDATE felling.logs
                   SET status = 'RECEIVED', volume_m3 = COALESCE(volume_m3, ?), version = version + 1,
                       updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, line.volumeM3(), user, line.logId());
        return true;
    }

    private LogIntakeResponse response(LogReceiptService.ConfirmedReceipt confirmed) {
        List<Long> ids = confirmed.lines().stream().map(LogReceiptLineResponse::logId).toList();
        int inStock = 0;
        for (Long id : ids) {
            inStock += jdbc.queryForObject("SELECT count(*) FROM inventory.stock_items WHERE log_id = ?",
                    Integer.class, id) > 0 ? 1 : 0;
        }
        return new LogIntakeResponse(confirmed.receipt().id(), confirmed.receipt().receiptNo(), ids.size(), inStock);
    }
}
