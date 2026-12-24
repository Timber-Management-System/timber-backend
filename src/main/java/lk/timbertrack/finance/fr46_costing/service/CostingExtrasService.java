package lk.timbertrack.finance.fr46_costing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.finance.fr46_costing.api.dto.BatchCostView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-46: cost per processing order, newest 200 orders. */
@Service
public class CostingExtrasService {

    private final JdbcTemplate jdbc;

    public CostingExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<BatchCostView> costPerBatch() {
        Map<Long, Map<String, BigDecimal>> entries = new LinkedHashMap<>();
        jdbc.query("""
                SELECT processing_order_id, COALESCE(category, 'OTHER') AS category, sum(amount) AS amount
                  FROM finance.cost_entries WHERE processing_order_id IS NOT NULL GROUP BY 1, 2 ORDER BY 1, 2
                """, rs -> {
                    entries.computeIfAbsent(rs.getLong("processing_order_id"), k -> new LinkedHashMap<>())
                            .put(rs.getString("category"), rs.getBigDecimal("amount"));
                });
        return jdbc.query("""
                SELECT o.id, o.order_no, o.status,
                       COALESCE((SELECT sum(i.volume_m3) FROM sawmill.processing_inputs i
                                  WHERE i.order_id = o.id AND NOT i.voided), 0) AS input_m3,
                       COALESCE((SELECT sum(p.total_m3) FROM sawmill.production_outputs p
                                  WHERE p.order_id = o.id AND p.status = 'POSTED'), 0) AS output_m3,
                       COALESCE((SELECT round(sum(i.volume_m3 * s.unit_cost), 2) FROM sawmill.processing_inputs i
                                   JOIN inventory.stock_items s ON s.log_id = i.log_id
                                  WHERE i.order_id = o.id AND NOT i.voided), 0) AS log_cost
                  FROM sawmill.processing_orders o WHERE o.status <> 'CANCELLED' ORDER BY o.id DESC LIMIT 200
                """, (rs, n) -> {
                    Map<String, BigDecimal> mine = entries.getOrDefault(rs.getLong("id"), Map.of());
                    BigDecimal total = mine.values().stream().filter(v -> v != null).reduce(rs.getBigDecimal("log_cost"), BigDecimal::add);
                    BigDecimal output = rs.getBigDecimal("output_m3");
                    return new BatchCostView(rs.getLong("id"), rs.getString("order_no"), rs.getString("status"),
                            rs.getBigDecimal("input_m3"), output, rs.getBigDecimal("log_cost"), mine, total,
                            output.signum() > 0 ? total.divide(output, 2, RoundingMode.HALF_UP) : null);
                });
    }
}
