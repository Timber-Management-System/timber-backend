package lk.timbertrack.finance.fr48_accounting_export.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportLineItem;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only parameterized SQL queries for FR-48 posted-data aggregation and user display-name lookup.
 * Strictly SELECT-only: accounting exports never mutate source invoices, payments, POs, or cost entries.
 */
@Service
public class PostedDataQueryService {

    private static final String CURRENCY = "LKR";

    private final NamedParameterJdbcTemplate jdbc;

    public PostedDataQueryService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record AggregationResult(int recordCount, List<ExportLineItem> lines) {
    }

    private record CostGroupRow(String costKey, int count, BigDecimal amountSum, LocalDate latestDate) {
    }

    /** Aggregates posted/cleared source records within [periodStart, periodEnd] for the selected scopes. */
    @Transactional(readOnly = true)
    public AggregationResult aggregatePostedData(
        LocalDate periodStart,
        LocalDate periodEnd,
        List<String> scopes,
        List<AccountMappingSnapshotItem> snapshot) {

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("start", periodStart)
            .addValue("end", periodEnd);

        int totalRecords = 0;
        List<ExportLineItem> lines = new ArrayList<>();

        for (String scope : scopes) {
            switch (scope) {
                case "invoices" -> totalRecords += appendIssuedInvoices(params, periodEnd, snapshot, lines);
                case "payments" -> totalRecords += appendClearedPayments(params, periodEnd, snapshot, lines);
                case "supplierBills" -> totalRecords += appendPostedSupplierBills(params, periodEnd, snapshot, lines);
                case "costJournals" -> totalRecords += appendCostJournals(params, periodEnd, snapshot, lines);
                default -> {
                    // Validated upstream by AccountingExportValidator.requireScopes
                }
            }
        }

        return new AggregationResult(totalRecords, lines);
    }

    /** Resolves user display names in one batch query for workspace/run views. */
    @Transactional(readOnly = true)
    public Map<Long, String> findUserFullNames(Collection<Long> userIds) {
        List<Long> ids = userIds == null
            ? List.of()
            : userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> names = new HashMap<>();
        jdbc.query(
            "SELECT id, full_name FROM auth.users WHERE id IN (:ids)",
            Map.of("ids", ids),
            rs -> {
                names.put(rs.getLong("id"), rs.getString("full_name"));
            });
        return names;
    }

    private int appendIssuedInvoices(
        MapSqlParameterSource params,
        LocalDate fallbackDate,
        List<AccountMappingSnapshotItem> snapshot,
        List<ExportLineItem> out) {

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COUNT(*) AS cnt,
                       COALESCE(SUM(subtotal), 0) AS subtotal_sum,
                       COALESCE(SUM(tax_total), 0) AS tax_sum,
                       COALESCE(SUM(total), 0) AS total_sum,
                       MAX(issue_date) AS latest_date
                  FROM sales.invoices
                 WHERE status = 'ISSUED'
                   AND issue_date BETWEEN :start AND :end
                """, params);

        int count = ((Number) row.get("cnt")).intValue();
        if (count == 0) {
            return 0;
        }
        LocalDate postingDate = toLocalDate(row.get("latest_date"), fallbackDate);
        BigDecimal subtotal = scaleMoney(row.get("subtotal_sum"));
        BigDecimal tax = scaleMoney(row.get("tax_sum"));
        BigDecimal total = scaleMoney(row.get("total_sum"));

        BigDecimal netRevenue = subtotal.signum() > 0 ? subtotal : total.subtract(tax).max(BigDecimal.ZERO);
        if (netRevenue.signum() > 0) {
            AccountMappingSnapshotItem salesMap = matchMapping(snapshot, List.of("sale", "revenue", "invoice", "timber"));
            out.add(new ExportLineItem(postingDate, "invoices", salesMap.systemItem(), salesMap.accountCode(),
                salesMap.accountName(), CURRENCY, netRevenue));
        }
        if (tax.signum() > 0) {
            AccountMappingSnapshotItem taxMap = matchMapping(snapshot, List.of("vat", "tax"));
            out.add(new ExportLineItem(postingDate, "invoices", taxMap.systemItem(), taxMap.accountCode(),
                taxMap.accountName(), CURRENCY, tax));
        }
        if (netRevenue.signum() == 0 && tax.signum() == 0 && total.signum() > 0) {
            AccountMappingSnapshotItem salesMap = matchMapping(snapshot, List.of("sale", "revenue", "invoice"));
            out.add(new ExportLineItem(postingDate, "invoices", salesMap.systemItem(), salesMap.accountCode(),
                salesMap.accountName(), CURRENCY, total));
        }
        return count;
    }

    private int appendClearedPayments(
        MapSqlParameterSource params,
        LocalDate fallbackDate,
        List<AccountMappingSnapshotItem> snapshot,
        List<ExportLineItem> out) {

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COUNT(*) AS cnt,
                       COALESCE(SUM(amount), 0) AS amount_sum,
                       MAX(paid_on) AS latest_date
                  FROM sales.payments
                 WHERE status = 'CLEARED'
                   AND paid_on BETWEEN :start AND :end
                """, params);

        int count = ((Number) row.get("cnt")).intValue();
        if (count == 0) {
            return 0;
        }
        LocalDate postingDate = toLocalDate(row.get("latest_date"), fallbackDate);
        BigDecimal amount = scaleMoney(row.get("amount_sum"));
        AccountMappingSnapshotItem paymentMap = matchMapping(snapshot, List.of("payment", "receipt", "cash", "bank", "receivable"));
        out.add(new ExportLineItem(postingDate, "payments", paymentMap.systemItem(), paymentMap.accountCode(),
            paymentMap.accountName(), CURRENCY, amount));
        return count;
    }

    private int appendPostedSupplierBills(
        MapSqlParameterSource params,
        LocalDate fallbackDate,
        List<AccountMappingSnapshotItem> snapshot,
        List<ExportLineItem> out) {

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COUNT(*) AS cnt,
                       COALESCE(SUM(total_lkr), 0) AS total_sum,
                       MAX(order_date) AS latest_date
                  FROM procurement.purchase_orders
                 WHERE status IN ('APPROVED', 'COMPLETED')
                   AND order_date BETWEEN :start AND :end
                """, params);

        int count = ((Number) row.get("cnt")).intValue();
        if (count == 0) {
            return 0;
        }
        LocalDate postingDate = toLocalDate(row.get("latest_date"), fallbackDate);
        BigDecimal amount = scaleMoney(row.get("total_sum"));
        AccountMappingSnapshotItem billMap = matchMapping(snapshot, List.of("supplier", "bill", "purchase", "payable"));
        out.add(new ExportLineItem(postingDate, "supplierBills", billMap.systemItem(), billMap.accountCode(),
            billMap.accountName(), CURRENCY, amount));
        return count;
    }

    private int appendCostJournals(
        MapSqlParameterSource params,
        LocalDate fallbackDate,
        List<AccountMappingSnapshotItem> snapshot,
        List<ExportLineItem> out) {

        List<CostGroupRow> rows = jdbc.query("""
                SELECT COALESCE(NULLIF(btrim(category), ''), source_type) AS cost_key,
                       COUNT(*) AS cnt,
                       COALESCE(SUM(amount), 0) AS amount_sum,
                       MAX(cost_date) AS latest_date
                  FROM finance.cost_entries
                 WHERE cost_date BETWEEN :start AND :end
                 GROUP BY COALESCE(NULLIF(btrim(category), ''), source_type)
                 ORDER BY cost_key ASC
                """, params, (rs, i) -> new CostGroupRow(
            rs.getString("cost_key"),
            rs.getInt("cnt"),
            scaleMoney(rs.getBigDecimal("amount_sum")),
            toLocalDate(rs.getDate("latest_date"), fallbackDate)));

        int count = 0;
        for (CostGroupRow row : rows) {
            count += row.count();
            String key = row.costKey() == null ? "" : row.costKey().toLowerCase(Locale.ROOT);
            AccountMappingSnapshotItem costMap = matchMapping(snapshot, List.of(key, "cost", "felling", "transport", "expense"));
            out.add(new ExportLineItem(row.latestDate(), "costJournals", costMap.systemItem(), costMap.accountCode(),
                costMap.accountName(), CURRENCY, row.amountSum()));
        }
        return count;
    }

    private static AccountMappingSnapshotItem matchMapping(
        List<AccountMappingSnapshotItem> snapshot,
        List<String> keywords) {

        for (String keyword : keywords) {
            if (keyword == null || keyword.isBlank()) {
                continue;
            }
            String needle = keyword.toLowerCase(Locale.ROOT);
            for (AccountMappingSnapshotItem item : snapshot) {
                String haystack = (item.systemItem() + " " + item.accountName()).toLowerCase(Locale.ROOT);
                if (haystack.contains(needle)) {
                    return item;
                }
            }
        }
        return snapshot.get(0);
    }

    private static BigDecimal scaleMoney(Object raw) {
        if (raw == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal value = raw instanceof BigDecimal bd ? bd : new BigDecimal(raw.toString());
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDate toLocalDate(Object raw, LocalDate fallback) {
        if (raw instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (raw instanceof LocalDate localDate) {
            return localDate;
        }
        return fallback;
    }
}
