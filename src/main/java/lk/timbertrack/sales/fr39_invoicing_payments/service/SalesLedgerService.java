package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Allocation;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CaseItem;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditNote;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditOverride;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Customer;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Delivery;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Inspection;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Invoice;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Line;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Message;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Order;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Payment;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Resolution;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the customer ledger (SalesLedgerView) from the sales tables: customers (FR-35), orders and dispatches (FR-36,
 * FR-38), invoices and payments (FR-39), credit overrides (FR-40), credit notes and cases (FR-41). Read only; the
 * owning FRs change their tables. Every query can be narrowed to one customer (the customer portal, FR-42).
 */
@Service
public class SalesLedgerService {

    /** Days to pay when a customer has no payment terms set. A customer without a credit limit is "cash only" (0). */
    public static final int DEFAULT_TERMS_DAYS = 30;

    private static final String CUSTOMERS = """
            SELECT c.customer_code, COALESCE(c.name, c.customer_code) AS name, c.type, COALESCE(c.credit_limit, 0) AS credit_limit,
                   COALESCE(c.payment_terms_days, %d) AS terms, c.on_hold, c.hold_reason, c.contact_name, c.email, c.phone,
                   COALESCE(c.portal_access, 'NONE') AS portal_access, c.portal_invited_at
              FROM sales.customers c
             WHERE (CAST(:customer AS bigint) IS NULL OR c.id = :customer)
             ORDER BY lower(COALESCE(c.name, c.customer_code)), c.id
            """.formatted(DEFAULT_TERMS_DAYS);

    private static final String INVOICES = """
            SELECT i.id, i.invoice_no, c.customer_code, o.order_no, d.dispatch_no, i.issue_date, i.due_date, i.tax_rate, i.status,
                   i.void_reason, u.full_name AS created_by
              FROM sales.invoices i
              JOIN sales.customers c ON c.id = i.customer_id
              LEFT JOIN sales.sales_orders o ON o.id = i.order_id
              LEFT JOIN sales.dispatches d ON d.id = i.dispatch_id
              LEFT JOIN auth.users u ON u.id = i.created_by
             WHERE (CAST(:customer AS bigint) IS NULL OR i.customer_id = :customer)
               AND (CAST(:invoice AS bigint) IS NULL OR i.id = :invoice)
             ORDER BY i.issue_date DESC NULLS LAST, i.id DESC
            """;

    private static final String LINES = """
            SELECT l.invoice_id, COALESCE(l.description, concat_ws(' ', COALESCE(l.species_name, s.common_name), l.grade)) AS description,
                   COALESCE(l.species_name, s.common_name) AS species, l.grade, l.quantity_m3, l.unit_price
              FROM sales.invoice_lines l
              JOIN sales.invoices i ON i.id = l.invoice_id
              LEFT JOIN admin.species s ON s.id = l.species_id
             WHERE (CAST(:customer AS bigint) IS NULL OR i.customer_id = :customer)
               AND (CAST(:invoice AS bigint) IS NULL OR i.id = :invoice)
             ORDER BY l.invoice_id, l.id
            """;

    private static final String PAYMENTS = """
            SELECT p.id, p.receipt_no, c.customer_code, p.paid_on, p.amount, p.method, p.reference, p.status,
                   u.full_name AS recorded_by, p.created_at
              FROM sales.payments p
              JOIN sales.customers c ON c.id = p.customer_id
              LEFT JOIN auth.users u ON u.id = p.created_by
             WHERE (CAST(:customer AS bigint) IS NULL OR p.customer_id = :customer)
               AND (CAST(:payment AS bigint) IS NULL OR p.id = :payment)
             ORDER BY p.paid_on DESC NULLS LAST, p.id DESC
            """;

    private static final String ALLOCATIONS = """
            SELECT a.payment_id, a.invoice_id, a.amount
              FROM sales.payment_allocations a
              JOIN sales.payments p ON p.id = a.payment_id
             WHERE a.invoice_id IS NOT NULL AND a.amount > 0
               AND (CAST(:customer AS bigint) IS NULL OR p.customer_id = :customer)
               AND (CAST(:payment AS bigint) IS NULL OR p.id = :payment)
             ORDER BY a.payment_id, a.id
            """;

    /** Credit notes: DRAFT and SUBMITTED are waiting for a decision; VOID means it was turned down. */
    private static final String CREDIT_NOTES = """
            SELECT cn.id, cn.credit_note_no, c.customer_code, cn.invoice_id, cn.case_id, cn.amount, cn.reason,
                   CASE cn.status WHEN 'APPROVED' THEN 'APPROVED' WHEN 'VOID' THEN 'REJECTED' ELSE 'PENDING' END AS status,
                   ru.full_name AS requested_by, au.full_name AS decided_by, cn.decision_note, cn.created_at
              FROM sales.credit_notes cn
              JOIN sales.invoices i ON i.id = cn.invoice_id
              JOIN sales.customers c ON c.id = i.customer_id
              LEFT JOIN auth.users ru ON ru.id = cn.created_by
              LEFT JOIN auth.users au ON au.id = cn.approved_by
             WHERE (CAST(:customer AS bigint) IS NULL OR i.customer_id = :customer)
             ORDER BY cn.created_at DESC, cn.id DESC
            """;

    /** Orders past draft, with a one-line product summary and the invoice that is not void. */
    private static final String ORDERS = """
            SELECT o.id, o.order_no, c.customer_code, o.order_date, COALESCE(o.amount_lkr, 0) AS amount, o.status, o.expected_date,
                   (SELECT i.id FROM sales.invoices i WHERE i.order_id = o.id AND i.status <> 'VOID' ORDER BY i.id DESC LIMIT 1) AS invoice_id,
                   (SELECT string_agg(concat_ws(' ', s.common_name, ol.size, CASE WHEN ol.grade IS NOT NULL THEN 'Grade ' || ol.grade END),
                                      ', ' ORDER BY ol.id)
                      FROM sales.sales_order_lines ol LEFT JOIN admin.species s ON s.id = ol.species_id
                     WHERE ol.order_id = o.id) AS summary,
                   (SELECT COALESCE(sum(ol.quantity_m3), 0) FROM sales.sales_order_lines ol WHERE ol.order_id = o.id) AS quantity
              FROM sales.sales_orders o
              JOIN sales.customers c ON c.id = o.customer_id
             WHERE o.status <> 'DRAFT'
               AND (CAST(:customer AS bigint) IS NULL OR o.customer_id = :customer)
             ORDER BY o.order_date DESC NULLS LAST, o.id DESC
            """;

    private static final String DELIVERIES = """
            SELECT d.order_id, d.dispatch_no, d.dispatch_date, v.reg_no, d.driver_name, d.status, d.received_by,
                   (SELECT COALESCE(sum(dl.quantity_m3), 0) FROM sales.dispatch_lines dl WHERE dl.dispatch_id = d.id) AS quantity
              FROM sales.dispatches d
              JOIN sales.sales_orders o ON o.id = d.order_id
              LEFT JOIN transport.vehicles v ON v.id = d.vehicle_id
             WHERE d.status <> 'CANCELLED'
               AND (CAST(:customer AS bigint) IS NULL OR o.customer_id = :customer)
             ORDER BY d.order_id, d.dispatch_date NULLS LAST, d.id
            """;

    private static final String OVERRIDES = """
            SELECT co.id, c.customer_code, o.order_no, co.amount_lkr, co.reason, co.status, ru.full_name AS requested_by,
                   co.created_at, au.full_name AS decided_by, co.decision_note
              FROM sales.credit_overrides co
              JOIN sales.customers c ON c.id = co.customer_id
              LEFT JOIN sales.sales_orders o ON o.id = co.order_id
              LEFT JOIN auth.users ru ON ru.id = COALESCE(co.requested_by, co.created_by)
              LEFT JOIN auth.users au ON au.id = co.approved_by
             WHERE (CAST(:customer AS bigint) IS NULL OR co.customer_id = :customer)
             ORDER BY co.created_at DESC, co.id DESC
            """;

    private static final String CASES = """
            SELECT k.id, k.case_no, k.type, c.customer_code, k.invoice_id, o.order_no, k.raised_at, k.due_by, k.channel, k.category,
                   k.description, k.status, u.full_name AS assigned_to
              FROM sales.cases k
              JOIN sales.customers c ON c.id = k.customer_id
              LEFT JOIN sales.sales_orders o ON o.id = k.order_id
              LEFT JOIN auth.users u ON u.id = k.assigned_to
             WHERE (CAST(:customer AS bigint) IS NULL OR k.customer_id = :customer)
               AND (CAST(:caseId AS bigint) IS NULL OR k.id = :caseId)
             ORDER BY k.raised_at DESC NULLS LAST, k.id DESC
            """;

    private static final String CASE_FILTER = """
            (CAST(:customer AS bigint) IS NULL OR k.customer_id = :customer) AND (CAST(:caseId AS bigint) IS NULL OR k.id = :caseId)
            """;

    private static final String CASE_ITEMS = """
            SELECT ci.case_id, COALESCE(ci.description, l.description, l.species_name, 'Item') AS description, ci.quantity_m3,
                   COALESCE(ci.unit_price, l.unit_price, 0) AS unit_price
              FROM sales.case_items ci
              JOIN sales.cases k ON k.id = ci.case_id
              LEFT JOIN sales.invoice_lines l ON l.id = ci.invoice_line_id
             WHERE %s
             ORDER BY ci.case_id, ci.id
            """.formatted(CASE_FILTER);

    private static final String CASE_INSPECTIONS = """
            SELECT ci.case_id, ci.accepted_m3, ci.condition, ci.notes, u.full_name AS inspected_by, ci.inspected_at, ci.stock_movement_id
              FROM sales.case_inspections ci
              JOIN sales.cases k ON k.id = ci.case_id
              LEFT JOIN auth.users u ON u.id = ci.inspected_by
             WHERE %s
            """.formatted(CASE_FILTER);

    /** The latest resolution of each case. One proposed with nothing to approve is APPROVED by its proposer. */
    private static final String CASE_RESOLUTIONS = """
            SELECT DISTINCT ON (r.case_id) r.case_id, r.type, COALESCE(r.amount, 0) AS amount, r.credit_note_id, r.note, r.status,
                   ru.full_name AS requested_by, COALESCE(au.full_name, CASE WHEN r.status = 'APPROVED' THEN ru.full_name END) AS decided_by
              FROM sales.case_resolutions r
              JOIN sales.cases k ON k.id = r.case_id
              LEFT JOIN auth.users ru ON ru.id = r.created_by
              LEFT JOIN auth.users au ON au.id = r.approved_by
             WHERE %s
             ORDER BY r.case_id, r.id DESC
            """.formatted(CASE_FILTER);

    private static final String CASE_MESSAGES = """
            SELECT m.case_id, COALESCE(m.sent_at, m.created_at) AS at, u.full_name AS author, m.body, m.internal
              FROM sales.case_messages m
              JOIN sales.cases k ON k.id = m.case_id
              LEFT JOIN auth.users u ON u.id = COALESCE(m.author_id, m.created_by)
             WHERE %s
             ORDER BY m.case_id, COALESCE(m.sent_at, m.created_at), m.id
            """.formatted(CASE_FILTER);

    private final NamedParameterJdbcTemplate jdbc;

    public SalesLedgerService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** The whole ledger (staff screens). */
    @Transactional(readOnly = true)
    public SalesLedgerView ledger() {
        return ledger(null);
    }

    /** The ledger of one customer (by sales.customers.id), or everyone's when customerId is null. */
    @Transactional(readOnly = true)
    public SalesLedgerView ledger(Long customerId) {
        MapSqlParameterSource p = params(customerId);
        return new SalesLedgerView(jdbc.query(CUSTOMERS, p, this::customer), invoices(p), payments(p),
                jdbc.query(CREDIT_NOTES, p, this::creditNote), orders(p), jdbc.query(OVERRIDES, p, this::override), cases(p));
    }

    /** One return or complaint as the ledger shows it (FR-41). */
    @Transactional(readOnly = true)
    public Case salesCase(long id) {
        List<Case> found = cases(params(null).addValue("caseId", id));
        if (found.isEmpty()) {
            throw new NotFoundException("case", id);
        }
        return found.get(0);
    }

    /** One invoice as the ledger shows it. */
    @Transactional(readOnly = true)
    public Invoice invoice(long id) {
        List<Invoice> found = invoices(params(null).addValue("invoice", id));
        if (found.isEmpty()) {
            throw new NotFoundException("invoice", id);
        }
        return found.get(0);
    }

    /** One payment as the ledger shows it. */
    @Transactional(readOnly = true)
    public Payment payment(long id) {
        List<Payment> found = payments(params(null).addValue("payment", id));
        if (found.isEmpty()) {
            throw new NotFoundException("payment", id);
        }
        return found.get(0);
    }

    /** The customer behind a customer code (any case), or 422 UNKNOWN_CUSTOMER on the customerCode field. */
    @Transactional(readOnly = true)
    public CustomerRef customerRef(String code) {
        List<CustomerRef> found = code == null || code.isBlank() ? List.of() : jdbc.query("""
                SELECT id, customer_code, COALESCE(name, customer_code) AS name, COALESCE(payment_terms_days, %d) AS terms,
                       credit_limit, on_hold
                  FROM sales.customers WHERE upper(customer_code) = upper(:code)
                """.formatted(DEFAULT_TERMS_DAYS), new MapSqlParameterSource("code", code.trim()),
                (rs, n) -> new CustomerRef(rs.getLong("id"), rs.getString("customer_code"), rs.getString("name"), rs.getInt("terms"),
                        rs.getBigDecimal("credit_limit"), rs.getBoolean("on_hold")));
        if (found.isEmpty()) {
            throw new ApiException(InvoicingErrorCode.UNKNOWN_CUSTOMER, "No customer with the code " + code,
                    Map.of("field", "customerCode"));
        }
        return found.get(0);
    }

    /** A customer as the sales services need it. */
    public record CustomerRef(long id, String code, String name, int termsDays, BigDecimal creditLimit, boolean onHold) {
    }

    private static MapSqlParameterSource params(Long customerId) {
        return new MapSqlParameterSource("customer", customerId).addValue("invoice", null).addValue("payment", null)
                .addValue("caseId", null);
    }

    private List<Invoice> invoices(MapSqlParameterSource p) {
        Map<Long, List<Line>> lines = new LinkedHashMap<>();
        jdbc.query(LINES, p, rs -> {
            lines.computeIfAbsent(rs.getLong("invoice_id"), k -> new ArrayList<>()).add(new Line(rs.getString("description"),
                    rs.getString("species"), rs.getString("grade"), rs.getBigDecimal("quantity_m3"), rs.getBigDecimal("unit_price")));
        });
        return jdbc.query(INVOICES, p, (rs, n) -> {
            long id = rs.getLong("id");
            return new Invoice(String.valueOf(id), rs.getString("invoice_no"), rs.getString("customer_code"), rs.getString("order_no"),
                    rs.getString("dispatch_no"), date(rs, "issue_date"), date(rs, "due_date"), lines.getOrDefault(id, List.of()),
                    rs.getBigDecimal("tax_rate"), rs.getString("status"), rs.getString("void_reason"), rs.getString("created_by"));
        });
    }

    private List<Payment> payments(MapSqlParameterSource p) {
        Map<Long, List<Allocation>> allocations = new LinkedHashMap<>();
        jdbc.query(ALLOCATIONS, p, rs -> {
            allocations.computeIfAbsent(rs.getLong("payment_id"), k -> new ArrayList<>())
                    .add(new Allocation(String.valueOf(rs.getLong("invoice_id")), rs.getBigDecimal("amount")));
        });
        return jdbc.query(PAYMENTS, p, (rs, n) -> {
            long id = rs.getLong("id");
            return new Payment(String.valueOf(id), rs.getString("receipt_no"), rs.getString("customer_code"), date(rs, "paid_on"),
                    rs.getBigDecimal("amount"), rs.getString("method"), rs.getString("reference"), allocations.getOrDefault(id, List.of()),
                    rs.getString("status"), rs.getString("recorded_by"), instant(rs, "created_at"));
        });
    }

    private List<Order> orders(MapSqlParameterSource p) {
        Map<Long, List<Delivery>> deliveries = new LinkedHashMap<>();
        jdbc.query(DELIVERIES, p, rs -> {
            deliveries.computeIfAbsent(rs.getLong("order_id"), k -> new ArrayList<>()).add(new Delivery(rs.getString("dispatch_no"),
                    date(rs, "dispatch_date"), rs.getString("reg_no"), rs.getString("driver_name"), rs.getString("status"),
                    rs.getBigDecimal("quantity"), rs.getString("received_by")));
        });
        return jdbc.query(ORDERS, p, (rs, n) -> {
            long id = rs.getLong("id");
            String summary = rs.getString("summary");
            return new Order(rs.getString("order_no"), rs.getString("customer_code"), date(rs, "order_date"),
                    summary == null || summary.isBlank() ? rs.getString("order_no") : summary, rs.getBigDecimal("quantity"),
                    rs.getBigDecimal("amount"), rs.getString("status"), date(rs, "expected_date"), idText(rs, "invoice_id"),
                    deliveries.getOrDefault(id, List.of()));
        });
    }

    private List<Case> cases(MapSqlParameterSource p) {
        Map<Long, List<CaseItem>> items = new LinkedHashMap<>();
        jdbc.query(CASE_ITEMS, p, rs -> {
            items.computeIfAbsent(rs.getLong("case_id"), k -> new ArrayList<>()).add(new CaseItem(rs.getString("description"),
                    rs.getBigDecimal("quantity_m3"), rs.getBigDecimal("unit_price")));
        });
        Map<Long, Inspection> inspections = new LinkedHashMap<>();
        jdbc.query(CASE_INSPECTIONS, p, rs -> {
            inspections.put(rs.getLong("case_id"), new Inspection(amount(rs.getBigDecimal("accepted_m3")), rs.getString("condition"),
                    rs.getString("notes"), rs.getString("inspected_by"), instant(rs, "inspected_at"), idText(rs, "stock_movement_id")));
        });
        Map<Long, Resolution> resolutions = new LinkedHashMap<>();
        jdbc.query(CASE_RESOLUTIONS, p, rs -> {
            resolutions.put(rs.getLong("case_id"), new Resolution(rs.getString("type"), rs.getBigDecimal("amount"),
                    idText(rs, "credit_note_id"), rs.getString("note"), rs.getString("requested_by"), rs.getString("status"),
                    rs.getString("decided_by")));
        });
        Map<Long, List<Message>> messages = new LinkedHashMap<>();
        jdbc.query(CASE_MESSAGES, p, rs -> {
            messages.computeIfAbsent(rs.getLong("case_id"), k -> new ArrayList<>()).add(new Message(instant(rs, "at"),
                    rs.getString("author"), rs.getString("body"), !rs.getBoolean("internal")));
        });
        return jdbc.query(CASES, p, (rs, n) -> {
            long id = rs.getLong("id");
            return new Case(String.valueOf(id), rs.getString("case_no"), rs.getString("type"), rs.getString("customer_code"),
                    idText(rs, "invoice_id"), rs.getString("order_no"), instant(rs, "raised_at"), date(rs, "due_by"),
                    rs.getString("channel"), rs.getString("category"), rs.getString("description"), items.getOrDefault(id, List.of()),
                    rs.getString("status"), rs.getString("assigned_to"), inspections.get(id), resolutions.get(id),
                    messages.getOrDefault(id, List.of()));
        });
    }

    private Customer customer(ResultSet rs, int n) throws SQLException {
        return new Customer(rs.getString("customer_code"), rs.getString("name"), rs.getString("type"), rs.getBigDecimal("credit_limit"),
                rs.getInt("terms"), rs.getBoolean("on_hold"), rs.getString("hold_reason"), rs.getString("contact_name"),
                rs.getString("email"), rs.getString("phone"), rs.getString("portal_access"), instant(rs, "portal_invited_at"));
    }

    private CreditNote creditNote(ResultSet rs, int n) throws SQLException {
        return new CreditNote(String.valueOf(rs.getLong("id")), rs.getString("credit_note_no"), rs.getString("customer_code"),
                idText(rs, "invoice_id"), idText(rs, "case_id"), rs.getBigDecimal("amount"), rs.getString("reason"),
                rs.getString("status"), rs.getString("requested_by"), rs.getString("decided_by"), rs.getString("decision_note"),
                instant(rs, "created_at"));
    }

    private CreditOverride override(ResultSet rs, int n) throws SQLException {
        return new CreditOverride(String.valueOf(rs.getLong("id")), rs.getString("customer_code"), rs.getString("order_no"),
                rs.getBigDecimal("amount_lkr"), rs.getString("reason"), rs.getString("status"), rs.getString("requested_by"),
                instant(rs, "created_at"), rs.getString("decided_by"), rs.getString("decision_note"));
    }

    static LocalDate date(ResultSet rs, String column) throws SQLException {
        Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    static String idText(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : String.valueOf(value);
    }

    /** Zero instead of null, for sums. */
    static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
