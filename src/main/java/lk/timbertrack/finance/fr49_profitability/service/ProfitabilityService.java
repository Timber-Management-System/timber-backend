package lk.timbertrack.finance.fr49_profitability.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData.Line;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData.Rate;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData.Settings;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-49 profitability, the same sums as the frontend's profitLines:
 *
 * <pre>
 *   revenue = quantity x unit price - the line's share of approved credit notes before VAT
 *             (share = line value / invoice subtotal; credit before VAT = credit / (1 + VAT rate))
 *   cost    = quantity x approved cost per m³ of each part (TIMBER, FELLING, TRANSPORT, SAWMILL, OVERHEAD)
 * </pre>
 *
 * Cost rates are FR-46's finance.cost_rates: APPROVED rows whose rate_type is a part name, value in LKR per m³; the rate
 * in force on the invoice date applies, and a missing rate counts as 0. The site is traced (FR-33) from the dispatched
 * stock: the log it was cut from, or the main log of the sawmill order that produced it, to the felled tree, its work
 * order and the site. Read-only SQL.
 */
@Service
public class ProfitabilityService {

    public static final List<String> PARTS = List.of("TIMBER", "FELLING", "TRANSPORT", "SAWMILL", "OVERHEAD");
    /** Shown when the timber of a line can't be traced to a site. */
    public static final String UNTRACED = "Not traced";
    /** How far back the lines go (the longest period on the screen is a year). */
    public static final int HISTORY_YEARS = 2;
    /** Used when no margin settings have been saved. */
    static final Settings DEFAULT_SETTINGS = new Settings(BigDecimal.valueOf(20), BigDecimal.valueOf(10), null,
            Map.of());

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private static final String LINES = """
            SELECT i.id, i.invoice_no, i.issue_date, c.customer_code, COALESCE(c.name, c.customer_code) AS customer_name,
                   COALESCE(i.tax_rate, 0) AS tax_rate,
                   COALESCE((SELECT sum(cn.amount) FROM sales.credit_notes cn WHERE cn.invoice_id = i.id AND cn.status = 'APPROVED'), 0)
                     AS credited,
                   COALESCE(l.species_name, s.common_name, '') AS species, COALESCE(l.grade, '') AS grade,
                   COALESCE(l.description, concat_ws(' ', COALESCE(l.species_name, s.common_name), l.grade)) AS product,
                   COALESCE(l.quantity_m3, 0) AS quantity, COALESCE(l.unit_price, 0) AS unit_price,
                   (SELECT st.name
                      FROM sales.dispatch_lines dl
                      JOIN sales.dispatches d ON d.id = dl.dispatch_id
                      JOIN inventory.stock_items si ON si.id = dl.stock_item_id
                      LEFT JOIN sawmill.production_output_lines pol ON pol.stock_item_id = si.id
                      LEFT JOIN sawmill.production_outputs po ON po.id = pol.output_id
                      LEFT JOIN LATERAL (SELECT pi.log_id FROM sawmill.processing_inputs pi WHERE pi.order_id = po.order_id
                                          ORDER BY pi.volume_m3 DESC NULLS LAST, pi.id LIMIT 1) main_log ON true
                      JOIN felling.logs lg ON lg.id = COALESCE(si.log_id, main_log.log_id)
                      JOIN felling.felled_trees ft ON ft.id = lg.felled_tree_id
                      JOIN felling.work_orders wo ON wo.id = ft.work_order_id
                      JOIN site.sites st ON st.id = wo.site_id
                     WHERE (d.id = i.dispatch_id OR (i.dispatch_id IS NULL AND d.order_id = i.order_id AND d.status <> 'CANCELLED'))
                       AND (l.species_id IS NULL OR si.species_id IS NULL OR si.species_id = l.species_id)
                     ORDER BY dl.quantity_m3 DESC NULLS LAST, dl.id
                     LIMIT 1) AS site
              FROM sales.invoices i
              JOIN sales.customers c ON c.id = i.customer_id
              JOIN sales.invoice_lines l ON l.invoice_id = i.id
              LEFT JOIN admin.species s ON s.id = l.species_id
             WHERE i.status = 'ISSUED' AND i.issue_date >= :from
             ORDER BY i.issue_date, i.id, l.id
            """;

    private record RawLine(long invoiceId, String invoiceNo, LocalDate issueDate, String customerCode, String customerName,
            BigDecimal taxRate, BigDecimal credited, String species, String grade, String product, BigDecimal quantity,
            BigDecimal unitPrice, String site) {

        BigDecimal value() {
            return quantity.multiply(unitPrice);
        }
    }

    private record RateRow(String part, LocalDate from, BigDecimal value) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    private final MarginTargetService marginTargets;

    public ProfitabilityService(NamedParameterJdbcTemplate jdbc, MarginTargetService marginTargets) {
        this.jdbc = jdbc;
        this.marginTargets = marginTargets;
    }

    @Transactional(readOnly = true)
    public ProfitabilityData data() {
        LocalDate today = CompanyClock.today();
        List<RateRow> rates = jdbc.query("""
                SELECT rate_type, effective_from, value FROM finance.cost_rates
                 WHERE status = 'APPROVED' AND rate_type IN (:parts) AND value IS NOT NULL
                 ORDER BY effective_from DESC, id DESC
                """, new MapSqlParameterSource("parts", PARTS), (rs, n) -> new RateRow(rs.getString("rate_type"),
                rs.getDate("effective_from").toLocalDate(), rs.getBigDecimal("value")));
        List<RawLine> raw = jdbc.query(LINES, new MapSqlParameterSource("from", today.minusYears(HISTORY_YEARS)), (rs, n) -> new RawLine(
                rs.getLong("id"), rs.getString("invoice_no"), rs.getDate("issue_date").toLocalDate(), rs.getString("customer_code"),
                rs.getString("customer_name"), rs.getBigDecimal("tax_rate"), rs.getBigDecimal("credited"), rs.getString("species"),
                rs.getString("grade"), rs.getString("product"), rs.getBigDecimal("quantity"), rs.getBigDecimal("unit_price"),
                rs.getString("site")));
        Map<Long, BigDecimal> subtotals = new LinkedHashMap<>();
        for (RawLine l : raw) {
            subtotals.merge(l.invoiceId(), l.value(), BigDecimal::add);
        }
        List<Line> lines = new ArrayList<>();
        for (RawLine l : raw) {
            lines.add(line(l, subtotals.get(l.invoiceId()).setScale(2, RoundingMode.HALF_UP), rates));
        }
        return new ProfitabilityData(lines, List.of(new Rate("*", "*", partsOn(today, rates))), settings(today));
    }

    private static Line line(RawLine l, BigDecimal subtotal, List<RateRow> rates) {
        BigDecimal value = l.value();
        BigDecimal share = subtotal.signum() > 0 ? value.divide(subtotal, MathContext.DECIMAL64) : BigDecimal.ZERO;
        BigDecimal creditExVat = l.credited().divide(BigDecimal.ONE.add(l.taxRate().divide(HUNDRED, MathContext.DECIMAL64)),
                MathContext.DECIMAL64);
        BigDecimal revenue = value.subtract(creditExVat.multiply(share)).setScale(2, RoundingMode.HALF_UP);
        Map<String, BigDecimal> parts = new LinkedHashMap<>();
        BigDecimal cost = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> rate : partsOn(l.issueDate(), rates).entrySet()) {
            BigDecimal part = rate.getValue().multiply(l.quantity()).setScale(2, RoundingMode.HALF_UP);
            parts.put(rate.getKey(), part);
            cost = cost.add(part);
        }
        return new Line(String.valueOf(l.invoiceId()), l.invoiceNo(), l.issueDate(), l.customerCode(), l.customerName(), l.species(),
                l.grade(), l.product(), l.site() == null ? UNTRACED : l.site(), l.quantity(), revenue, cost, parts);
    }

    /** Cost per m³ of each part in force on a day (0 when none was approved by then). */
    private static Map<String, BigDecimal> partsOn(LocalDate day, List<RateRow> rates) {
        Map<String, BigDecimal> parts = new LinkedHashMap<>();
        for (String part : PARTS) {
            parts.put(part, rates.stream().filter(r -> r.part().equals(part) && !r.from().isAfter(day)).findFirst()
                    .map(RateRow::value).orElse(BigDecimal.ZERO));
        }
        return parts;
    }

    private Settings settings(LocalDate today) {
        return jdbc.query("""
                SELECT target_margin_pct, warning_margin_pct, warn_within_pts FROM finance.margin_settings
                 WHERE effective_from <= :today AND target_margin_pct IS NOT NULL AND warning_margin_pct IS NOT NULL
                 ORDER BY effective_from DESC, id DESC
                 LIMIT 1
                """, new MapSqlParameterSource("today", today), (rs, n) -> new Settings(rs.getBigDecimal("target_margin_pct"),
                rs.getBigDecimal("warning_margin_pct"), rs.getBigDecimal("warn_within_pts"), marginTargets.targetsByName(today)))
                .stream().findFirst().orElse(DEFAULT_SETTINGS);
    }
}
