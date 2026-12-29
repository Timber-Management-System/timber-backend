package lk.timbertrack.inventory.fr34_stock_valuation.service;

import java.time.LocalDate;

import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.SnapshotView;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-34: Stores one stock valuation snapshot per stock item and business day.
 * Repeated requests on the same day refresh the existing snapshots.
 */
@Service
public class StockValuationExtrasService {

    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public StockValuationExtrasService(
            JdbcTemplate jdbc,
            AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional
    public SnapshotView takeSnapshot() {

        LocalDate today = CompanyClock.today();
        Long user = CurrentUser.idOrNull();

        jdbc.update("""
                INSERT INTO inventory.stock_valuation_snapshots
                    (snapshot_date, item_id, location_id, quantity_m3,
                     unit_cost, value_lkr, created_by, updated_by)
                SELECT
                    ?, id, location_id, on_hand_m3,
                    unit_cost,
                    round(on_hand_m3 * COALESCE(unit_cost, 0), 2),
                    ?, ?
                FROM inventory.stock_items
                ON CONFLICT (snapshot_date, item_id)
                DO UPDATE SET
                    location_id = EXCLUDED.location_id,
                    quantity_m3 = EXCLUDED.quantity_m3,
                    unit_cost = EXCLUDED.unit_cost,
                    value_lkr = EXCLUDED.value_lkr,
                    updated_at = now(),
                    updated_by = EXCLUDED.updated_by,
                    version = inventory.stock_valuation_snapshots.version + 1
                """, today, user, user);

        SnapshotView view = jdbc.queryForObject("""
                SELECT
                    count(*),
                    count(*) FILTER (WHERE unit_cost IS NULL),
                    COALESCE(sum(value_lkr), 0)
                FROM inventory.stock_valuation_snapshots
                WHERE snapshot_date = ?
                """,
                (rs, rowNum) -> new SnapshotView(
                        today,
                        rs.getLong(1),
                        rs.getLong(2),
                        rs.getBigDecimal(3)
                ),
                today
        );

        audit.record(
                "SNAPSHOT",
                "inventory.stock_valuation_snapshots",
                null,
                null,
                view
        );

        return view;
    }
}
