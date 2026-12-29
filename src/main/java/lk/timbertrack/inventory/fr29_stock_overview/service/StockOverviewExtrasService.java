package lk.timbertrack.inventory.fr29_stock_overview.service;

import java.util.List;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockSummaryView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-29: totals over inventory.stock_items. */
@Service
public class StockOverviewExtrasService {

    private final JdbcTemplate jdbc;

    public StockOverviewExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public StockSummaryView summary() {
        StockSummaryView.Total total = jdbc.queryForObject("""
                SELECT count(*), COALESCE(sum(on_hand_m3), 0), COALESCE(sum(reserved_m3), 0),
                       COALESCE(sum(on_hand_m3 - reserved_m3), 0) FROM inventory.stock_items
                """, (rs, i) -> new StockSummaryView.Total(rs.getLong(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4)));
        return new StockSummaryView(total, group("COALESCE(sp.common_name, 'Unknown')"), group("COALESCE(s.grade, 'Ungraded')"),
                group("s.status"));
    }

    private List<StockSummaryView.Group> group(String key) {
        return jdbc.query("SELECT " + key + " AS k, count(*), sum(s.on_hand_m3), sum(s.reserved_m3) FROM inventory.stock_items s"
                + " LEFT JOIN admin.species sp ON sp.id = s.species_id GROUP BY 1 ORDER BY 1",
                (rs, i) -> new StockSummaryView.Group(rs.getString(1), rs.getLong(2), rs.getBigDecimal(3), rs.getBigDecimal(4)));
    }
}
