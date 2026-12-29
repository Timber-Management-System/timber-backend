package lk.timbertrack.inventory.fr30_stock_by_location.service;

import java.util.List;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationStockView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-30: stock grouped by location, rolled up through the location tree. */
@Service
public class StockByLocationExtrasService {

    private final JdbcTemplate jdbc;

    public StockByLocationExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<LocationStockView> stockByLocation() {
        return jdbc.query("""
                WITH RECURSIVE tree(root_id, id) AS (
                    SELECT id, id FROM inventory.locations
                    UNION
                    SELECT t.root_id, c.id FROM tree t JOIN inventory.locations c ON c.parent_id = t.id
                ), own AS (
                    SELECT location_id, count(*) AS items, sum(on_hand_m3) AS m3,
                           sum(on_hand_m3 * COALESCE(unit_cost, 0)) AS value
                      FROM inventory.stock_items WHERE on_hand_m3 > 0 GROUP BY location_id
                )
                SELECT l.id, l.code, l.name, l.type, l.parent_id,
                       COALESCE(max(o.items) FILTER (WHERE o.location_id = l.id), 0) AS items,
                       COALESCE(max(o.m3) FILTER (WHERE o.location_id = l.id), 0) AS m3,
                       round(COALESCE(max(o.value) FILTER (WHERE o.location_id = l.id), 0), 2) AS value,
                       COALESCE(sum(o.items), 0) AS total_items, COALESCE(sum(o.m3), 0) AS total_m3,
                       round(COALESCE(sum(o.value), 0), 2) AS total_value
                  FROM inventory.locations l
                  JOIN tree t ON t.root_id = l.id
                  LEFT JOIN own o ON o.location_id = t.id
                 WHERE l.active
                 GROUP BY l.id, l.code, l.name, l.type, l.parent_id
                 ORDER BY l.code
                """, (rs, i) -> new LocationStockView(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                rs.getString("type"), rs.getObject("parent_id", Long.class), rs.getLong("items"), rs.getBigDecimal("m3"),
                rs.getBigDecimal("value"), rs.getLong("total_items"), rs.getBigDecimal("total_m3"),
                rs.getBigDecimal("total_value")));
    }
}
