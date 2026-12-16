package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeAlertsResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeAlertsResponse.CountVarianceAlert;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeAlertsResponse.LowStockItemAlert;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-32 Stock take and alerts: endpoints that are not plain create / read / update.
 */
@Service
public class StockTakeAlertsExtrasService {

    private final JdbcTemplate jdbc;

    public StockTakeAlertsExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * GET /api/v1/inventory/stock-take/alerts
     * Returns stock items below min_threshold_m3 and stock-take counts with a non-zero variance.
     */
    @Transactional(readOnly = true)
    public StockTakeAlertsResponse alerts(Map<String, String> params) {
        Long locationId = parseLongOrNull(params != null ? params.get("locationId") : null);
        Long sessionId = parseLongOrNull(params != null ? params.get("sessionId") : null);

        List<LowStockItemAlert> lowStockItems = queryLowStockItems(locationId);
        List<CountVarianceAlert> varianceAlerts = queryVarianceAlerts(locationId, sessionId);

        return new StockTakeAlertsResponse(
                lowStockItems.size(),
                varianceAlerts.size(),
                lowStockItems,
                varianceAlerts);
    }

    private List<LowStockItemAlert> queryLowStockItems(Long locationId) {
        StringBuilder sql = new StringBuilder("""
                SELECT si.id,
                       si.item_code,
                       si.item_type,
                       si.grade,
                       si.location_id,
                       loc.code AS location_code,
                       loc.name AS location_name,
                       si.on_hand_m3,
                       si.reserved_m3,
                       (si.on_hand_m3 - si.reserved_m3) AS available_m3,
                       si.min_threshold_m3,
                       (si.min_threshold_m3 - si.on_hand_m3) AS deficit_m3,
                       si.status
                  FROM inventory.stock_items si
                  LEFT JOIN inventory.locations loc ON loc.id = si.location_id
                 WHERE si.min_threshold_m3 IS NOT NULL
                   AND si.on_hand_m3 < si.min_threshold_m3
                """);
        List<Object> args = new ArrayList<>();
        if (locationId != null) {
            sql.append(" AND si.location_id = ?");
            args.add(locationId);
        }
        sql.append(" ORDER BY (si.min_threshold_m3 - si.on_hand_m3) DESC, si.id ASC");

        return jdbc.query(sql.toString(), (rs, rowNum) -> new LowStockItemAlert(
                rs.getLong("id"),
                rs.getString("item_code"),
                rs.getString("item_type"),
                rs.getString("grade"),
                rs.getObject("location_id", Long.class),
                rs.getString("location_code"),
                rs.getString("location_name"),
                rs.getBigDecimal("on_hand_m3"),
                rs.getBigDecimal("reserved_m3"),
                rs.getBigDecimal("available_m3"),
                rs.getBigDecimal("min_threshold_m3"),
                rs.getBigDecimal("deficit_m3"),
                rs.getString("status")), args.toArray());
    }

    private List<CountVarianceAlert> queryVarianceAlerts(Long locationId, Long sessionId) {
        StringBuilder sql = new StringBuilder("""
                SELECT c.id,
                       c.session_id,
                       s.session_no,
                       s.count_date,
                       s.status AS session_status,
                       c.item_id,
                       si.item_code,
                       c.system_m3,
                       c.physical_m3,
                       c.variance_m3,
                       c.variance_pct,
                       c.status,
                       c.adjustment_id,
                       c.counted_at
                  FROM inventory.stock_take_counts c
                  JOIN inventory.stock_take_sessions s ON s.id = c.session_id
                  LEFT JOIN inventory.stock_items si ON si.id = c.item_id
                 WHERE c.variance_m3 IS NOT NULL
                   AND c.variance_m3 <> 0
                """);
        List<Object> args = new ArrayList<>();
        if (locationId != null) {
            sql.append(" AND s.location_id = ?");
            args.add(locationId);
        }
        if (sessionId != null) {
            sql.append(" AND c.session_id = ?");
            args.add(sessionId);
        }
        sql.append(" ORDER BY c.id DESC");

        return jdbc.query(sql.toString(), (rs, rowNum) -> {
            java.sql.Date countDateSql = rs.getDate("count_date");
            LocalDate countDate = countDateSql != null ? countDateSql.toLocalDate() : null;
            Timestamp countedAtSql = rs.getTimestamp("counted_at");
            Instant countedAt = countedAtSql != null ? countedAtSql.toInstant() : null;
            BigDecimal varianceM3 = rs.getBigDecimal("variance_m3");

            return new CountVarianceAlert(
                    rs.getLong("id"),
                    rs.getLong("session_id"),
                    rs.getString("session_no"),
                    countDate,
                    rs.getString("session_status"),
                    rs.getObject("item_id", Long.class),
                    rs.getString("item_code"),
                    rs.getBigDecimal("system_m3"),
                    rs.getBigDecimal("physical_m3"),
                    varianceM3,
                    rs.getBigDecimal("variance_pct"),
                    rs.getString("status"),
                    rs.getObject("adjustment_id", Long.class),
                    countedAt);
        }, args.toArray());
    }

    private static Long parseLongOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

