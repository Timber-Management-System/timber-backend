package lk.timbertrack.reporting.fr51_felling_production.service;

import static lk.timbertrack.reporting.common.service.ReportExport.num;
import static lk.timbertrack.reporting.common.service.ReportExport.text;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportTable;
import lk.timbertrack.reporting.fr51_felling_production.api.dto.FellingProductionReport;
import lk.timbertrack.reporting.fr51_felling_production.api.dto.FellingProductionReport.Felling;
import lk.timbertrack.reporting.fr51_felling_production.api.dto.FellingProductionReport.Run;
import lk.timbertrack.reporting.fr51_felling_production.api.dto.FellingProductionReport.Settings;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-51 felling, production and yield report. Read-only SQL over the felling (FR-16, FR-17) and sawmill (FR-25, FR-26)
 * tables; the volume method and bark basis come from the FR-57 volume settings.
 */
@Service
public class FellingProductionService {

    public static final List<String> WASTAGE_KINDS = List.of("SAWDUST", "SLABS", "TRIMMINGS", "DEFECTS");
    /** Wastage disposals that count as a by-product (sold or reused). */
    public static final List<String> BY_PRODUCT_DISPOSALS = List.of("SOLD", "REUSED", "FIREWOOD", "FUEL");
    public static final BigDecimal DEFAULT_TARGET = BigDecimal.valueOf(50);
    public static final BigDecimal DEFAULT_LOW = BigDecimal.valueOf(42);
    /** Without from and to the report covers the last two years, so the page can switch periods without reloading. */
    public static final int DEFAULT_YEARS = 2;

    private static final String FELLING = """
            WITH tree AS (
                SELECT ft.felled_on,
                       COALESCE(st.name, st.site_code, pst.name, pst.site_code, 'Unknown site') AS site,
                       COALESCE(fp.permit_no, '') AS permit_ref,
                       fp.volume_method,
                       COALESCE(sp.common_name, 'Unknown species') AS species,
                       GREATEST((SELECT count(*) FROM felling.logs l WHERE l.felled_tree_id = ft.id AND l.status <> 'VOIDED'),
                                COALESCE(ft.log_count, 0)) AS logs,
                       COALESCE(ft.total_volume_m3, 0) AS volume
                  FROM felling.felled_trees ft
                  LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
                  LEFT JOIN site.sites st ON st.id = wo.site_id
                  LEFT JOIN licence.felling_permits fp ON fp.id = COALESCE(ft.permit_id, wo.permit_id)
                  LEFT JOIN site.sites pst ON pst.id = fp.site_id
                  LEFT JOIN admin.species sp ON sp.id = ft.species_id
                 WHERE ft.status <> 'VOIDED' AND ft.felled_on BETWEEN :from AND :to
            )
            SELECT felled_on, site, permit_ref, species, max(volume_method) AS volume_method, count(*) AS trees, sum(logs) AS logs,
                   sum(volume) AS volume
              FROM tree
             GROUP BY felled_on, site, permit_ref, species
             ORDER BY felled_on DESC, site, permit_ref, species
            """;

    private static final String RUNS = """
            WITH output AS (
                SELECT o.order_id, o.produced_on,
                       COALESCE(o.total_m3, (SELECT sum(l.volume_m3) FROM sawmill.production_output_lines l WHERE l.output_id = o.id), 0) AS m3
                  FROM sawmill.production_outputs o
                 WHERE o.status IN ('SAVED', 'POSTED') AND o.order_id IS NOT NULL
            ), per_order AS (
                SELECT order_id, max(produced_on) AS produced_on, sum(m3) AS output_m3 FROM output GROUP BY order_id
            )
            SELECT po.id, po.order_no, per_order.produced_on, COALESCE(m.name, m.machine_code, 'No machine') AS machine,
                   COALESCE(sp.common_name, 'Unknown species') AS species,
                   (SELECT count(*) FROM sawmill.processing_inputs i WHERE i.order_id = po.id) AS logs,
                   (SELECT COALESCE(sum(i.volume_m3), 0) FROM sawmill.processing_inputs i WHERE i.order_id = po.id) AS input_m3,
                   per_order.output_m3
              FROM per_order
              JOIN sawmill.processing_orders po ON po.id = per_order.order_id
              LEFT JOIN sawmill.machines m ON m.id = po.machine_id
              LEFT JOIN admin.species sp ON sp.id = po.species_id
             WHERE per_order.produced_on BETWEEN :from AND :to
             ORDER BY per_order.produced_on DESC, po.id DESC
            """;

    private static final String WASTAGE = """
            SELECT o.order_id, upper(trim(COALESCE(w.type, ''))) AS type, COALESCE(sum(w.volume_m3), 0) AS m3,
                   COALESCE(sum(w.volume_m3) FILTER (WHERE upper(trim(COALESCE(w.disposal, ''))) IN (:byProduct)), 0) AS by_product
              FROM sawmill.production_wastage w
              JOIN sawmill.production_outputs o ON o.id = w.output_id
             WHERE o.status IN ('SAVED', 'POSTED') AND o.order_id IN (:orders)
             GROUP BY o.order_id, upper(trim(COALESCE(w.type, '')))
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final VolumeSettingService volumes;
    private final ReportExport export;

    public FellingProductionService(NamedParameterJdbcTemplate jdbc, VolumeSettingService volumes, ReportExport export) {
        this.jdbc = jdbc;
        this.volumes = volumes;
        this.export = export;
    }

    /** GET /reports/felling-production (JSON). from and to (yyyy-MM-dd) are optional. */
    @Transactional(readOnly = true)
    public FellingProductionReport report(Map<String, String> params) {
        LocalDate to = date(params, "to", CompanyClock.today());
        LocalDate from = date(params, "from", to.minusYears(DEFAULT_YEARS));
        if (from.isAfter(to)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "from must be on or before to");
        }
        VolumeSettingService.CurrentVolumeSettings current = volumes.current();
        String method = current.method().name();
        String basis = current.barkBasis();
        MapSqlParameterSource p = new MapSqlParameterSource("from", from).addValue("to", to);

        List<Felling> felling = jdbc.query(FELLING, p, (rs, i) -> new Felling(rs.getObject("felled_on", LocalDate.class), rs.getString("site"),
                rs.getString("permit_ref"), rs.getString("species"), rs.getInt("trees"), rs.getInt("logs"), rs.getBigDecimal("volume"), basis,
                rs.getString("volume_method") == null ? method : rs.getString("volume_method")));

        record Order(long id, String no, LocalDate date, String machine, String species, int logs, BigDecimal in, BigDecimal out) {
        }
        List<Order> orders = jdbc.query(RUNS, p, (rs, i) -> new Order(rs.getLong("id"), rs.getString("order_no"),
                rs.getObject("produced_on", LocalDate.class), rs.getString("machine"), rs.getString("species"), rs.getInt("logs"),
                rs.getBigDecimal("input_m3"), rs.getBigDecimal("output_m3")));
        Map<Long, Map<String, BigDecimal>> wastage = new HashMap<>();
        Map<Long, BigDecimal> byProduct = new HashMap<>();
        if (!orders.isEmpty()) {
            jdbc.query(WASTAGE, new MapSqlParameterSource("orders", orders.stream().map(Order::id).toList())
                    .addValue("byProduct", BY_PRODUCT_DISPOSALS), rs -> {
                        long order = rs.getLong("order_id");
                        wastage.computeIfAbsent(order, k -> zero()).merge(kind(rs.getString("type")), rs.getBigDecimal("m3"), BigDecimal::add);
                        byProduct.merge(order, rs.getBigDecimal("by_product"), BigDecimal::add);
                    });
        }
        List<Run> runs = orders.stream().map(o -> new Run(o.no(), o.date(), o.machine(), o.species(), o.logs(), o.in(), basis, o.out(), basis,
                method, wastage.getOrDefault(o.id(), zero()), byProduct.getOrDefault(o.id(), BigDecimal.ZERO))).toList();
        return new FellingProductionReport(from, to, felling, runs, settings(method, basis));
    }

    /** GET /reports/felling-production?format=csv|pdf: felling by day, site and species, and the production runs with yield. */
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> file(ReportExport.Format format, Map<String, String> params) {
        FellingProductionReport report = report(params);
        List<List<String>> fellingRows = report.felling().stream().map(f -> List.of(text(f.date()), f.site(), f.permitRef(), f.species(),
                String.valueOf(f.trees()), String.valueOf(f.logs()), num(f.volumeM3()))).toList();
        List<List<String>> runRows = new ArrayList<>();
        for (Run r : report.runs()) {
            BigDecimal waste = r.wastage().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            runRows.add(List.of(r.orderId(), text(r.date()), r.machine(), r.species(), String.valueOf(r.logs()), num(r.inputM3()),
                    num(r.outputM3()), r.inputM3().signum() > 0 ? num(yieldPct(r.inputM3(), r.outputM3())) : "", num(waste), num(r.byProductM3()),
                    r.outputM3().compareTo(r.inputM3()) > 0 ? "Output above input (BR-14): left out of yield" : ""));
        }
        Settings s = report.settings();
        List<ReportTable> tables = List.of(
                new ReportTable("Felling", List.of("Date", "Site", "Permit", "Species", "Trees", "Logs", "m³"), new float[] {8, 18, 10, 12, 6, 6, 8},
                        fellingRows, "No trees felled in this period."),
                new ReportTable("Production and yield", List.of("Order", "Date", "Machine", "Species", "Logs", "Input m³", "Output m³", "Yield %",
                        "Wastage m³", "By-product m³", "Check"), new float[] {8, 7, 10, 9, 5, 7, 7, 6, 7, 7, 17}, runRows,
                        "No production saved in this period."));
        String subtitle = report.from() + " to " + report.to() + "  ·  " + s.method().charAt(0) + s.method().substring(1).toLowerCase(Locale.ROOT)
                + ", " + s.barkBasis().replace('_', ' ').toLowerCase(Locale.ROOT) + "  ·  Yield target " + num(s.yieldTargetPct()) + "%";
        return export.file(format, "felling-production", "Felling, production and yield", subtitle, tables, Instant.now());
    }

    private Settings settings(String method, String basis) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT ("values"->>'yieldTargetPct')::numeric AS target, ("values"->>'yieldLowPct')::numeric AS low
                  FROM admin.system_settings WHERE section = 'production'
                """, Map.of());
        BigDecimal target = rows.isEmpty() || rows.get(0).get("target") == null ? DEFAULT_TARGET : (BigDecimal) rows.get(0).get("target");
        BigDecimal low = rows.isEmpty() || rows.get(0).get("low") == null ? DEFAULT_LOW : (BigDecimal) rows.get(0).get("low");
        return new Settings(method, basis, target, low);
    }

    static BigDecimal yieldPct(BigDecimal in, BigDecimal out) {
        return out.multiply(BigDecimal.valueOf(100)).divide(in, 1, RoundingMode.HALF_UP);
    }

    /** Free-text wastage types: SAWDUST, SLAB(S), TRIMMING(S) or OFFCUTS; anything else counts as DEFECTS. */
    static String kind(String type) {
        String t = type == null ? "" : type;
        if (t.startsWith("SAWDUST")) {
            return "SAWDUST";
        }
        if (t.startsWith("SLAB")) {
            return "SLABS";
        }
        if (t.startsWith("TRIM") || t.startsWith("OFFCUT")) {
            return "TRIMMINGS";
        }
        return "DEFECTS";
    }

    private static Map<String, BigDecimal> zero() {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        WASTAGE_KINDS.forEach(k -> m.put(k, BigDecimal.ZERO));
        return m;
    }

    private static LocalDate date(Map<String, String> params, String name, LocalDate fallback) {
        String value = params.get(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, name + " must be a date (yyyy-MM-dd)");
        }
    }
}
