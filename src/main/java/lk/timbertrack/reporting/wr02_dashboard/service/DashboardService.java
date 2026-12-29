package lk.timbertrack.reporting.wr02_dashboard.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.wr02_dashboard.api.dto.DashboardView;
import lk.timbertrack.reporting.wr02_dashboard.api.dto.DashboardView.Kpi;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * WR-02 Dashboards: live figures for the signed-in user's role. A figure appears only when the user may read its
 * area, so a changed role permission also changes the dashboard. Customer accounts get no company figures.
 */
@Service
public class DashboardService {

    /** One figure: the area needed to see it, and how to count it. */
    private record Figure(String area, String label, String href, String sql, String kind, String tone) {
    }

    private static Figure count(String area, String label, String href, String sql) {
        return new Figure(area, label, href, sql, "count", null);
    }

    private static Figure warn(String area, String label, String href, String sql) {
        return new Figure(area, label, href, sql, "count", "warn");
    }

    private static Figure money(String area, String label, String href, String sql) {
        return new Figure(area, label, href, sql, "money", null);
    }

    private static Figure volume(String area, String label, String href, String sql) {
        return new Figure(area, label, href, sql, "volume", null);
    }

    private static final Figure ACTIVE_PERMITS = count("LICENCES_PERMITS", "Active permits", "/licence-permit/felling-permit",
            "SELECT count(*) FROM licence.felling_permits WHERE status = 'ACTIVE' AND (expires_on IS NULL OR expires_on >= :today)");
    private static final Figure EXPIRING = warn("LICENCES_PERMITS", "Expiring ≤ 30 days", "/licence-permit/expiry-alerts",
            "SELECT count(*) FROM licence.felling_permits WHERE status = 'ACTIVE' AND expires_on BETWEEN :today AND :in30");
    private static final Figure TREES_WAITING = warn("TREES_FELLING", "Trees awaiting approval", "/site-tree/tree-approval",
            "SELECT count(*) FROM site.trees WHERE status = 'PENDING_APPROVAL'");
    private static final Figure SURVEYED = count("TREES_FELLING", "Trees surveyed (month)", "/site-tree/tree-survey",
            "SELECT count(*) FROM site.trees WHERE surveyed_on >= :month");
    private static final Figure WORK_ORDERS = count("TREES_FELLING", "Work orders in progress", "/felling/work-orders",
            "SELECT count(*) FROM felling.work_orders WHERE status = 'IN_PROGRESS'");
    private static final Figure LOGS_IN_YARD = count("INVENTORY", "Logs in yard", "/inventory/stock-overview",
            "SELECT count(*) FROM felling.logs WHERE status = 'RECEIVED'");
    private static final Figure STOCK = volume("INVENTORY", "Finished stock", "/inventory/stock-overview",
            "SELECT COALESCE(sum(on_hand_m3), 0) FROM inventory.stock_items");
    private static final Figure LOW_STOCK = warn("INVENTORY", "Low-stock items", "/inventory/stock-take-alerts",
            "SELECT count(*) FROM inventory.stock_items WHERE min_threshold_m3 IS NOT NULL AND on_hand_m3 - reserved_m3 < min_threshold_m3");
    private static final Figure TRIPS_TODAY = count("TRANSPORT", "Trips today", "/transport/trips",
            "SELECT count(*) FROM transport.trips WHERE status <> 'CANCELLED' AND COALESCE(departed_at, planned_departure) >= :todayStart");
    private static final Figure IN_TRANSIT = count("TRANSPORT", "In transit", "/transport/trips",
            "SELECT count(*) FROM transport.trips WHERE status = 'IN_TRANSIT'");
    private static final Figure DISCREPANCIES = warn("TRANSPORT", "Discrepancies open", "/transport/reconciliation",
            "SELECT count(*) FROM transport.trips WHERE status = 'DISCREPANCY'");
    private static final Figure VEHICLES = count("TRANSPORT", "Vehicles available", "/transport/vehicles-drivers",
            "SELECT count(*) FROM transport.vehicles WHERE status = 'ACTIVE'");
    private static final Figure ORDERS_IN_PROGRESS = count("PRODUCTION", "Orders in progress", "/sawmill/processing-orders",
            "SELECT count(*) FROM sawmill.processing_orders WHERE status = 'IN_PROGRESS'");
    private static final Figure OPEN_PROCESSING = count("PRODUCTION", "Open processing orders", "/sawmill/processing-orders",
            "SELECT count(*) FROM sawmill.processing_orders WHERE status IN ('NOT_STARTED', 'IN_PROGRESS')");
    private static final Figure SALES_MONTH = money("CUSTOMERS_SALES", "Sales (month)", "/sales/quotations-orders",
            "SELECT COALESCE(sum(amount_lkr), 0) FROM sales.sales_orders WHERE status NOT IN ('DRAFT', 'CANCELLED') AND order_date >= :month");
    private static final Figure QUOTATIONS = count("CUSTOMERS_SALES", "Open quotations", "/sales/quotations-orders",
            "SELECT count(*) FROM sales.quotations WHERE status IN ('DRAFT', 'PENDING', 'APPROVED', 'SENT')");
    private static final Figure TO_DISPATCH = count("CUSTOMERS_SALES", "Orders to dispatch", "/sales/dispatch",
            "SELECT count(*) FROM sales.sales_orders WHERE status = 'READY'");
    private static final Figure RECEIVABLES = money("INVOICES_PAYMENTS", "Receivables", "/reports/sales-receivables",
            "SELECT COALESCE(sum(total - paid_total), 0) FROM sales.invoices WHERE status = 'ISSUED'");
    private static final Figure OVERDUE = money("INVOICES_PAYMENTS", "Overdue", "/sales/credit-control",
            "SELECT COALESCE(sum(total - paid_total), 0) FROM sales.invoices WHERE status = 'ISSUED' AND due_date < :today");
    private static final Figure OPEN_POS = count("PROCUREMENT", "Open purchase orders", "/procurement/suppliers-purchase-orders",
            "SELECT count(*) FROM procurement.purchase_orders WHERE status IN ('DRAFT', 'PENDING', 'APPROVED')");
    private static final Figure DELIVERIES_DUE = count("PROCUREMENT", "Deliveries due (week)", "/procurement/goods-received",
            "SELECT count(*) FROM procurement.purchase_orders WHERE status = 'APPROVED' AND expected_date BETWEEN :today AND :in7");
    private static final Figure ACTIVE_USERS = count("USERS_SETTINGS", "Active users", "/user-access/user-management",
            "SELECT count(*) FROM auth.users WHERE status = 'ACTIVE'");
    private static final Figure LOCKED = warn("USERS_SETTINGS", "Locked accounts", "/user-access/user-management",
            "SELECT count(*) FROM auth.users WHERE status = 'LOCKED'");

    private static final Map<String, List<Figure>> BY_ROLE = Map.ofEntries(
            Map.entry("ADMIN", List.of(ACTIVE_USERS, LOCKED, ACTIVE_PERMITS, TREES_WAITING, IN_TRANSIT, STOCK)),
            Map.entry("MANAGEMENT", List.of(ACTIVE_PERMITS, LOGS_IN_YARD, STOCK, SALES_MONTH, EXPIRING, LOW_STOCK)),
            Map.entry("OWNER", List.of(SALES_MONTH, RECEIVABLES, OVERDUE, STOCK, EXPIRING, ACTIVE_PERMITS)),
            Map.entry("COMPLIANCE", List.of(ACTIVE_PERMITS, EXPIRING, TREES_WAITING, DISCREPANCIES)),
            Map.entry("YARD_MANAGER", List.of(LOGS_IN_YARD, TRIPS_TODAY, OPEN_PROCESSING, LOW_STOCK, STOCK)),
            Map.entry("TRANSPORT", List.of(TRIPS_TODAY, IN_TRANSIT, DISCREPANCIES, VEHICLES)),
            Map.entry("SALES", List.of(SALES_MONTH, QUOTATIONS, TO_DISPATCH, STOCK)),
            Map.entry("ACCOUNTANT", List.of(RECEIVABLES, OVERDUE, SALES_MONTH, OPEN_POS)),
            Map.entry("FORESTRY_SUPERVISOR", List.of(SURVEYED, TREES_WAITING, WORK_ORDERS, ACTIVE_PERMITS)),
            Map.entry("SAWMILL_MANAGER", List.of(ORDERS_IN_PROGRESS, OPEN_PROCESSING, LOGS_IN_YARD, STOCK)),
            Map.entry("PURCHASING", List.of(LOW_STOCK, OPEN_POS, DELIVERIES_DUE)),
            Map.entry("AUDITOR", List.of(ACTIVE_PERMITS, DISCREPANCIES, RECEIVABLES, ACTIVE_USERS)),
            Map.entry("FIELD_TEAM", List.of(WORK_ORDERS, SURVEYED, TREES_WAITING)));

    private final NamedParameterJdbcTemplate jdbc;

    public DashboardService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public DashboardView dashboard() {
        AppUserDetails user = CurrentUser.get().orElseThrow();
        List<DashboardView.Widget> widgets = new ArrayList<>();
        List<Kpi> kpis = new ArrayList<>();
        if (user.getCustomerId() == null) {
            Set<String> authorities = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
            LocalDate today = CompanyClock.today();
            MapSqlParameterSource p = new MapSqlParameterSource("today", today).addValue("in7", today.plusDays(7))
                    .addValue("in30", today.plusDays(30)).addValue("month", today.withDayOfMonth(1))
                    .addValue("todayStart", Timestamp.from(today.atStartOfDay(CompanyClock.ZONE).toInstant()));
            for (Figure f : figures(user.getId())) {
                if (authorities.contains("PERM_" + f.area() + "_READ")) {
                    kpis.add(kpi(f, p));
                }
            }
            if (authorities.contains("PERM_TRANSPORT_READ")) {
                widgets.add(recentTrips());
            }
        }
        widgets.add(notifications(user.getId()));
        return new DashboardView("WR-02", "Dashboard", kpis, widgets);
    }

    /** The figures of the user's roles. A custom role sees every figure its permissions allow. */
    private List<Figure> figures(Long userId) {
        List<String> roles = jdbc.queryForList("""
                SELECT r.code FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id WHERE ur.user_id = :user ORDER BY r.id
                """, new MapSqlParameterSource("user", userId), String.class);
        List<Figure> figures = roles.stream().flatMap(r -> BY_ROLE.getOrDefault(r, List.of()).stream()).distinct().limit(6).toList();
        if (!figures.isEmpty()) {
            return figures;
        }
        return BY_ROLE.values().stream().flatMap(List::stream).distinct().sorted((a, b) -> a.label().compareTo(b.label())).toList();
    }

    private Kpi kpi(Figure f, MapSqlParameterSource p) {
        BigDecimal n = jdbc.queryForObject(f.sql(), p, BigDecimal.class);
        if (n == null) {
            n = BigDecimal.ZERO;
        }
        String value = switch (f.kind()) {
            case "money" -> "Rs. " + String.format("%,d", n.setScale(0, RoundingMode.HALF_UP).longValue());
            case "volume" -> n.setScale(1, RoundingMode.HALF_UP).toPlainString() + " m³";
            default -> n.toBigInteger().toString();
        };
        return new Kpi(f.label(), value, null, f.tone() != null && n.signum() > 0 ? f.tone() : null, f.href());
    }

    private DashboardView.Widget recentTrips() {
        List<List<String>> rows = jdbc.query("""
                SELECT tr.trip_no, COALESCE(v.reg_no, '-') AS reg_no, COALESCE(tr.destination, '-') AS destination, tr.status
                  FROM transport.trips tr LEFT JOIN transport.vehicles v ON v.id = tr.vehicle_id
                 ORDER BY tr.id DESC LIMIT 5
                """, (rs, i) -> List.of(rs.getString("trip_no"), rs.getString("reg_no"), rs.getString("destination"),
                rs.getString("status")));
        return new DashboardView.Widget("table", "Recent trips", "wide", List.of("Trip", "Vehicle", "Destination", "Status"),
                rows, null, "/transport/trips");
    }

    private DashboardView.Widget notifications(Long userId) {
        List<DashboardView.Item> items = jdbc.query("""
                SELECT title, severity FROM admin.notifications WHERE user_id = :user AND read_at IS NULL
                 ORDER BY id DESC LIMIT 5
                """, new MapSqlParameterSource("user", userId),
                (rs, i) -> new DashboardView.Item(rs.getString("title"), null, "CRITICAL".equals(rs.getString("severity")) ? "crit" : "neutral"));
        if (items.isEmpty()) {
            items = List.of(new DashboardView.Item("No unread notifications", null, "ok"));
        }
        return new DashboardView.Widget("list", "Notifications", "narrow", null, null, items, null);
    }
}
