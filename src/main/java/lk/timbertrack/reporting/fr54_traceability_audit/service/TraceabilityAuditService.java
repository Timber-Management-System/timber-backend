package lk.timbertrack.reporting.fr54_traceability_audit.service;

import static lk.timbertrack.reporting.common.service.ReportExport.num;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportTable;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.TraceabilityData;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.TraceabilityData.Node;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-54 traceability and audit: builds the trace graph with read-only SQL over the licence, felling, transport, sawmill
 * and sales tables, and reconciles each permit from quota to sale (BR-03, BR-11).
 */
@Service
public class TraceabilityAuditService {

    private static final String PERMITS = """
            SELECT p.id, p.permit_no, COALESCE(s.name, s.site_code, '') AS site, p.issued_on,
                   COALESCE(p.total_quota_m3, (SELECT sum(q.quota_m3) FROM licence.permit_species_quotas q WHERE q.permit_id = p.id)) AS quota,
                   (SELECT string_agg(DISTINCT sp.common_name, ', ') FROM licence.permit_species_quotas q
                      JOIN admin.species sp ON sp.id = q.species_id WHERE q.permit_id = p.id) AS species
              FROM licence.felling_permits p
              LEFT JOIN site.sites s ON s.id = p.site_id
             WHERE p.status IN ('ACTIVE', 'SUSPENDED', 'EXPIRED', 'CLOSED')
             ORDER BY p.permit_no
            """;

    private static final String TREES = """
            SELECT ft.id, t.tag_no, ft.felled_on, COALESCE(sp.common_name, '') AS species, COALESCE(st.name, st.site_code, '') AS site,
                   fp.id AS permit_id
              FROM felling.felled_trees ft
              LEFT JOIN site.trees t ON t.id = ft.tree_id
              LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
              LEFT JOIN site.sites st ON st.id = wo.site_id
              LEFT JOIN licence.felling_permits fp ON fp.id = COALESCE(ft.permit_id, wo.permit_id)
              LEFT JOIN admin.species sp ON sp.id = ft.species_id
             WHERE ft.status <> 'VOIDED'
             ORDER BY ft.id
            """;

    private static final String LOGS = """
            SELECT l.id, l.log_no, l.felled_tree_id, l.volume_m3, l.status, (l.created_at AT TIME ZONE 'Asia/Colombo')::date AS made_on,
                   COALESCE(sp.common_name, '') AS species,
                   (SELECT tl.volume_m3 FROM transport.trip_logs tl WHERE tl.log_id = l.id ORDER BY tl.id DESC LIMIT 1) AS loaded,
                   (SELECT rl.volume_m3 FROM sawmill.log_receipt_lines rl JOIN sawmill.log_receipts r ON r.id = rl.receipt_id
                     WHERE rl.log_id = l.id AND r.status IN ('CONFIRMED', 'COMPLETED') LIMIT 1) AS received,
                   EXISTS (SELECT 1 FROM sawmill.processing_inputs i WHERE i.log_id = l.id) AS issued
              FROM felling.logs l
              LEFT JOIN admin.species sp ON sp.id = l.species_id
             WHERE l.status <> 'VOIDED'
             ORDER BY l.id
            """;

    private static final String ORDERS = """
            SELECT po.id, po.order_no, po.planned_date, COALESCE(sp.common_name, '') AS species, i.log_id
              FROM sawmill.processing_orders po
              JOIN sawmill.processing_inputs i ON i.order_id = po.id
              LEFT JOIN admin.species sp ON sp.id = po.species_id
             WHERE po.status <> 'CANCELLED'
             ORDER BY po.id, i.id
            """;

    private static final String BATCHES = """
            SELECT o.id, o.batch_no, o.order_id, o.produced_on,
                   COALESCE(o.total_m3, (SELECT sum(l.volume_m3) FROM sawmill.production_output_lines l WHERE l.output_id = o.id)) AS m3,
                   (SELECT string_agg(DISTINCT l.product, ', ') FROM sawmill.production_output_lines l WHERE l.output_id = o.id) AS product
              FROM sawmill.production_outputs o
             WHERE o.status IN ('SAVED', 'POSTED') AND o.order_id IS NOT NULL
             ORDER BY o.id
            """;

    private static final String SALES = """
            SELECT DISTINCT pol.output_id, i.invoice_no, i.issue_date, c.customer_code, COALESCE(c.name, c.customer_code) AS customer
              FROM sawmill.production_output_lines pol
              JOIN sales.dispatch_lines dl ON dl.stock_item_id = pol.stock_item_id
              JOIN sales.dispatches d ON d.id = dl.dispatch_id
              JOIN sales.invoices i ON i.dispatch_id = d.id OR (i.dispatch_id IS NULL AND i.order_id = d.order_id)
              JOIN sales.customers c ON c.id = i.customer_id
             WHERE i.status NOT IN ('DRAFT', 'VOID') AND d.status <> 'CANCELLED'
             ORDER BY i.invoice_no
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final SettingsService settings;
    private final ReportExport export;

    public TraceabilityAuditService(NamedParameterJdbcTemplate jdbc, SettingsService settings, ReportExport export) {
        this.jdbc = jdbc;
        this.settings = settings;
        this.export = export;
    }

    /** Node ids are the numbers people search for; a number used twice gets its kind in front (TREE:T-12). */
    private static final class Ids {
        private final Set<String> used = new HashSet<>();

        String take(String kind, String preferred) {
            String id = preferred;
            if (!used.add(id.toUpperCase(Locale.ROOT))) {
                id = kind + ":" + preferred;
                used.add(id.toUpperCase(Locale.ROOT));
            }
            return id;
        }
    }

    /** GET /reports/traceability (JSON). */
    @Transactional(readOnly = true)
    public TraceabilityData data() {
        List<Node> nodes = graph();
        BigDecimal tolerance = settings.transportTolerancePct();
        return new TraceabilityData(nodes, tolerance, TraceReconciliation.all(nodes, tolerance));
    }

    List<Node> graph() {
        Ids ids = new Ids();
        List<Node> nodes = new ArrayList<>();
        Map<Long, String> permitIds = new HashMap<>();
        Map<Long, String> treeIds = new HashMap<>();
        Map<Long, String> logIds = new HashMap<>();
        Map<Long, String> batchIds = new HashMap<>();

        jdbc.query(PERMITS, Map.of(), rs -> {
            String id = ids.take("PERMIT", rs.getString("permit_no"));
            permitIds.put(rs.getLong("id"), id);
            String species = rs.getString("species");
            nodes.add(new Node(id, "PERMIT", rs.getString("permit_no"),
                    rs.getString("site") + (species == null ? "" : " · " + species), rs.getObject("issued_on", LocalDate.class), List.of(),
                    rs.getBigDecimal("quota"), null, null));
        });
        jdbc.query(TREES, Map.of(), rs -> {
            String tag = rs.getString("tag_no") == null ? "TREE-" + rs.getLong("id") : rs.getString("tag_no");
            String id = ids.take("TREE", tag);
            treeIds.put(rs.getLong("id"), id);
            long permit = rs.getLong("permit_id");
            List<String> parents = rs.wasNull() || !permitIds.containsKey(permit) ? List.of() : List.of(permitIds.get(permit));
            nodes.add(new Node(id, "TREE", tag, join(rs.getString("species"), rs.getString("site")), rs.getObject("felled_on", LocalDate.class),
                    parents, null, null, null));
        });
        jdbc.query(LOGS, Map.of(), rs -> {
            String id = ids.take("LOG", rs.getString("log_no"));
            logIds.put(rs.getLong("id"), id);
            String tree = treeIds.get(rs.getLong("felled_tree_id"));
            BigDecimal m3 = rs.getBigDecimal("volume_m3");
            BigDecimal loaded = rs.getBigDecimal("loaded");
            BigDecimal received = rs.getBigDecimal("received");
            boolean atMill = "RECEIVED".equals(rs.getString("status")) || "PROCESSED".equals(rs.getString("status")) || rs.getBoolean("issued");
            if (received == null && atMill) {
                received = loaded != null ? loaded : m3;
            }
            nodes.add(new Node(id, "LOG", rs.getString("log_no"), join(rs.getString("species"), m3 == null ? null : num(m3) + " m³"),
                    rs.getObject("made_on", LocalDate.class), tree == null ? List.of() : List.of(tree), m3, loaded != null ? loaded : m3, received));
        });
        Map<Long, Node> orders = new LinkedHashMap<>();
        Map<Long, String> orderIds = new HashMap<>();
        jdbc.query(ORDERS, Map.of(), rs -> {
            long order = rs.getLong("id");
            Node n = orders.get(order);
            if (n == null) {
                String id = ids.take("PRODUCTION", rs.getString("order_no"));
                orderIds.put(order, id);
                n = new Node(id, "PRODUCTION", rs.getString("order_no"), rs.getString("species"), rs.getObject("planned_date", LocalDate.class),
                        new ArrayList<>(), null, null, null);
                orders.put(order, n);
            }
            String log = logIds.get(rs.getLong("log_id"));
            if (log != null && !n.parents().contains(log)) {
                n.parents().add(log);
            }
        });
        nodes.addAll(orders.values());
        jdbc.query(BATCHES, Map.of(), rs -> {
            String order = orderIds.get(rs.getLong("order_id"));
            if (order == null) {
                return;
            }
            String id = ids.take("BATCH", rs.getString("batch_no"));
            batchIds.put(rs.getLong("id"), id);
            nodes.add(new Node(id, "BATCH", rs.getString("batch_no"), rs.getString("product"), rs.getObject("produced_on", LocalDate.class),
                    List.of(order), rs.getBigDecimal("m3"), null, null));
        });
        Map<String, Node> invoices = new LinkedHashMap<>();
        Map<String, Node> customers = new LinkedHashMap<>();
        jdbc.query(SALES, Map.of(), rs -> {
            String batch = batchIds.get(rs.getLong("output_id"));
            if (batch == null) {
                return;
            }
            String invoiceNo = rs.getString("invoice_no");
            Node invoice = invoices.get(invoiceNo);
            if (invoice == null) {
                invoice = new Node(ids.take("INVOICE", invoiceNo), "INVOICE", invoiceNo, rs.getString("customer"),
                        rs.getObject("issue_date", LocalDate.class), new ArrayList<>(), null, null, null);
                invoices.put(invoiceNo, invoice);
            }
            if (!invoice.parents().contains(batch)) {
                invoice.parents().add(batch);
            }
            String code = rs.getString("customer_code");
            Node customer = customers.get(code);
            if (customer == null) {
                customer = new Node(ids.take("CUSTOMER", code), "CUSTOMER", rs.getString("customer"), code, null, new ArrayList<>(), null, null,
                        null);
                customers.put(code, customer);
            }
            if (!customer.parents().contains(invoice.id())) {
                customer.parents().add(invoice.id());
            }
        });
        nodes.addAll(invoices.values());
        nodes.addAll(customers.values());
        return nodes;
    }

    /** GET /reports/traceability?format=csv|pdf: the permit-to-sale reconciliation and the logs that break BR-03. */
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> file(ReportExport.Format format) {
        TraceabilityData data = data();
        List<List<String>> rows = data.rows().stream().map(r -> List.of(r.permit(), r.site(), num(r.quotaM3()), num(r.felledM3()),
                num(r.receivedM3()), num(r.inTransitM3()), num(r.transportDiffM3()), num(r.transportDiffPct()), num(r.sawnInputM3()),
                num(r.outputM3()), num(r.soldM3()), num(r.inYardM3()), r.status().replace('_', ' ').toLowerCase(Locale.ROOT))).toList();
        Map<String, Node> byId = new HashMap<>();
        data.nodes().forEach(n -> byId.put(n.id().toUpperCase(Locale.ROOT), n));
        List<List<String>> broken = data.nodes().stream().filter(n -> "LOG".equals(n.kind()) && !traceable(n, byId))
                .map(n -> List.of(n.label(), n.sub() == null ? "" : n.sub(), n.parents().isEmpty() ? "No tree recorded" : "Tree has no permit"))
                .toList();
        List<ReportTable> tables = List.of(
                new ReportTable("Permit-to-sale reconciliation", List.of("Permit", "Site", "Quota m³", "Felled m³", "Received m³", "In transit m³",
                        "Transport diff m³", "Transport diff %", "Sawn input m³", "Output m³", "Sold m³", "In yard m³", "Status"),
                        new float[] {9, 12, 6, 6, 7, 7, 7, 7, 7, 7, 6, 6, 9}, rows, "No approved permits."),
                new ReportTable("Logs that do not trace back to a tree and permit (BR-03)", List.of("Log", "Details", "Problem"),
                        new float[] {20, 40, 40}, broken, "Every log traces back to a tree and a permit."));
        return export.file(format, "traceability-audit", "Traceability and audit", "As of " + CompanyClock.today() + "  ·  Transport tolerance "
                + num(data.tolerancePercent()) + "% (BR-11)", tables, Instant.now());
    }

    /** BR-03: a log must lead to a tree, and that tree to a permit. */
    static boolean traceable(Node log, Map<String, Node> byId) {
        return log.parents().stream().map(p -> byId.get(p.toUpperCase(Locale.ROOT)))
                .anyMatch(t -> t != null && "TREE".equals(t.kind())
                        && t.parents().stream().anyMatch(p -> byId.get(p.toUpperCase(Locale.ROOT)) != null
                                && "PERMIT".equals(byId.get(p.toUpperCase(Locale.ROOT)).kind())));
    }

    private static String join(String a, String b) {
        if (a == null || a.isBlank()) {
            return b;
        }
        return b == null || b.isBlank() ? a : a + " · " + b;
    }
}
