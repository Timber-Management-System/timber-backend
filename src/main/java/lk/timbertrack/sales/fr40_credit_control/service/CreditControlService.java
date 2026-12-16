package lk.timbertrack.sales.fr40_credit_control.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lk.timbertrack.businessrules.br08_credit_limit.CreditLimitRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditOverride;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditControlView;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditEventView;
import lk.timbertrack.sales.fr40_credit_control.api.dto.DecisionInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.HoldInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.LimitInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.OverrideInput;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-40 credit control. BR-08: a customer's exposure (unpaid invoices + orders not invoiced yet) stays within their
 * credit limit, and a customer on hold gets no new orders or dispatches. An order over the limit goes through only with
 * an override that a second person approved (BR-07). Holds, limit changes and reminders are logged in
 * sales.credit_events and the audit log (BR-09). The sums match the frontend's customerPosition.
 */
@Service
public class CreditControlService {

    /** BR-09: same minimum as the frontend (ADJUSTMENT_REASON_MIN). */
    public static final int REASON_MIN = 10;
    /** Highest credit limit accepted (LKR). */
    public static final BigDecimal MAX_LIMIT = new BigDecimal("1000000000000");

    /** What a customer owes and has on order, as BR-08 counts it. */
    public record Position(BigDecimal creditLimit, boolean onHold, BigDecimal outstanding, BigDecimal uninvoiced) {

        public BigDecimal exposure() {
            return outstanding.add(uninvoiced);
        }
    }

    private record OrderRow(long id, String orderNo, long customerId, String status, BigDecimal amount, boolean invoiced) {
    }

    private record OverrideRow(long id, long customerId, String status, Long requestedBy) {
    }

    private static final String EVENTS = """
            SELECT e.id, c.customer_code, e.event, e.at, u.full_name AS by_name, e.note, e.from_value, e.to_value
              FROM sales.credit_events e
              JOIN sales.customers c ON c.id = e.customer_id
              LEFT JOIN auth.users u ON u.id = e.by_user
             ORDER BY e.at DESC, e.id DESC
             LIMIT 500
            """;

    /** Unpaid balance of issued invoices (cleared payments and approved credit notes taken off) and orders not invoiced. */
    private static final String POSITION = """
            SELECT COALESCE(c.credit_limit, 0) AS credit_limit, c.on_hold,
                   COALESCE((SELECT sum(GREATEST(0, COALESCE(i.total, 0)
                              - COALESCE((SELECT sum(a.amount) FROM sales.payment_allocations a
                                            JOIN sales.payments p ON p.id = a.payment_id
                                           WHERE a.invoice_id = i.id AND p.status = 'CLEARED'), 0)
                              - COALESCE((SELECT sum(cn.amount) FROM sales.credit_notes cn
                                           WHERE cn.invoice_id = i.id AND cn.status = 'APPROVED'), 0)))
                               FROM sales.invoices i WHERE i.customer_id = c.id AND i.status = 'ISSUED'), 0) AS outstanding,
                   COALESCE((SELECT sum(COALESCE(o.amount_lkr, 0)) FROM sales.sales_orders o
                              WHERE o.customer_id = c.id AND o.status NOT IN ('DRAFT', 'CANCELLED')
                                AND (CAST(:skip AS bigint) IS NULL OR o.id <> :skip)
                                AND NOT EXISTS (SELECT 1 FROM sales.invoices i WHERE i.order_id = o.id AND i.status <> 'VOID')), 0)
                     AS uninvoiced
              FROM sales.customers c
             WHERE c.id = :customer
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final SalesLedgerService ledger;
    private final CreditReminderMailer mailer;

    public CreditControlService(NamedParameterJdbcTemplate jdbc, AuditService audit, SalesLedgerService ledger,
            CreditReminderMailer mailer) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.ledger = ledger;
        this.mailer = mailer;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public CreditControlView data() {
        return new CreditControlView(ledger.ledger(), jdbc.query(EVENTS, new MapSqlParameterSource(), this::event));
    }

    /** BR-08 position of a customer (by sales.customers.id). */
    @Transactional(readOnly = true)
    public Position position(long customerId) {
        return position(customerId, null);
    }

    /**
     * BR-08 for orders (FR-36) and dispatches (FR-38): throws BR-08 CREDIT_HOLD when the customer is on hold or the
     * order takes them over their limit, unless the order has an approved override. The order is counted once.
     */
    @Transactional(readOnly = true)
    public void requireCredit(long orderId) {
        OrderRow order = order(orderId);
        Position p = position(order.customerId(), order.id());
        boolean approved = Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM sales.credit_overrides WHERE order_id = :id AND status = 'APPROVED')",
                new MapSqlParameterSource("id", orderId), Boolean.class));
        // A hold blocks everything (as the frontend's checkCreditLimit): an approved override only lifts the limit.
        CreditLimitRule.check(p.onHold(), p.creditLimit(), p.exposure(), order.amount(), approved && !p.onHold());
    }

    // ---- overrides (S-18.17) --------------------------------------------------------------------------------------

    /** Ask to let one order through over the limit. Only when it is really needed, and once per order. */
    @Transactional
    public CreditOverride requestOverride(OverrideInput in) {
        String reason = reason(in.reason(), "reason");
        CustomerRef customer = ledger.customerRef(in.customerCode());
        List<OrderRow> found = jdbc.query("""
                SELECT o.id, o.order_no, o.customer_id, o.status, COALESCE(o.amount_lkr, 0) AS amount,
                       EXISTS (SELECT 1 FROM sales.invoices i WHERE i.order_id = o.id AND i.status <> 'VOID') AS invoiced
                  FROM sales.sales_orders o
                 WHERE upper(o.order_no) = upper(:ref) AND o.customer_id = :customer
                   FOR NO KEY UPDATE OF o
                """, new MapSqlParameterSource("ref", in.orderRef().trim()).addValue("customer", customer.id()), this::orderRow);
        if (found.isEmpty()) {
            throw new NotFoundException("order", in.orderRef());
        }
        OrderRow order = found.get(0);
        if (order.invoiced() || List.of("DRAFT", "CANCELLED", "DELIVERED").contains(order.status())) {
            throw new ApiException(CreditErrorCode.ORDER_NOT_ELIGIBLE,
                    "Order " + order.orderNo() + " is " + (order.invoiced() ? "already invoiced" : order.status()) + " and needs no override",
                    Map.of("field", "orderRef"));
        }
        Boolean open = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM sales.credit_overrides WHERE order_id = :id AND status <> 'REJECTED')",
                new MapSqlParameterSource("id", order.id()), Boolean.class);
        if (Boolean.TRUE.equals(open)) {
            throw new ApiException(CreditErrorCode.ALREADY_REQUESTED, "Order " + order.orderNo() + " already has an override request",
                    Map.of("field", "orderRef"));
        }
        Position p = position(customer.id(), order.id());
        if (p.onHold()) {
            throw new ApiException(CreditErrorCode.CUSTOMER_ON_HOLD, customer.name() + " is on credit hold; release the hold first");
        }
        if (p.exposure().add(order.amount()).compareTo(p.creditLimit()) <= 0) {
            throw new ApiException(CreditErrorCode.NOT_NEEDED, "Order " + order.orderNo() + " fits in the customer's credit limit");
        }
        Long user = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.credit_overrides (customer_id, order_id, amount_lkr, reason, status, requested_by, created_by, updated_by)
                VALUES (:customer, :order, :amount, :reason, 'PENDING', :user, :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("customer", customer.id()).addValue("order", order.id()).addValue("amount", order.amount())
                .addValue("reason", reason).addValue("user", user), Long.class);
        CreditOverride saved = override(customer.id(), id);
        audit.record("CREATE", "sales.credit_overrides", id, null, saved);
        return saved;
    }

    /** Approve or reject a pending override. BR-07: not by the person who asked. A rejection says why. */
    @Transactional
    public CreditOverride decide(long id, DecisionInput in) {
        List<OverrideRow> rows = jdbc.query("""
                SELECT id, customer_id, status, COALESCE(requested_by, created_by) AS requested_by
                  FROM sales.credit_overrides WHERE id = :id FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", id), (rs, n) -> new OverrideRow(rs.getLong("id"), rs.getLong("customer_id"),
                rs.getString("status"), (Long) rs.getObject("requested_by", Long.class)));
        if (rows.isEmpty()) {
            throw new NotFoundException("credit override", id);
        }
        OverrideRow row = rows.get(0);
        if (!"PENDING".equals(row.status())) {
            throw new ApiException(CreditErrorCode.NOT_PENDING, "This request was already " + row.status().toLowerCase(Locale.ROOT));
        }
        Long user = CurrentUser.idOrNull();
        if (user != null && Objects.equals(user, row.requestedBy())) {
            throw new ApiException(CreditErrorCode.SELF_APPROVAL, "BR-07: someone else must decide a request you made");
        }
        boolean approve = "APPROVED".equals(in.decision());
        String note = in.note() == null || in.note().isBlank() ? null : in.note().trim();
        if (!approve) {
            note = reason(in.note(), "note");
        }
        CreditOverride before = override(row.customerId(), id);
        jdbc.update("""
                UPDATE sales.credit_overrides
                   SET status = :status, approved_by = :user, decision_note = :note, decided_at = now(),
                       updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", id).addValue("status", in.decision()).addValue("user", user).addValue("note", note));
        CreditOverride after = override(row.customerId(), id);
        audit.record(approve ? "APPROVE" : "REJECT", "sales.credit_overrides", id, before, after);
        return after;
    }

    // ---- holds, limits and reminders --------------------------------------------------------------------------------

    /** Put a customer on credit hold (new orders and dispatches blocked, BR-08) or release them. */
    @Transactional
    public void setHold(String customerCode, HoldInput in) {
        String reason = reason(in.reason(), "reason");
        CustomerRef customer = lockCustomer(customerCode);
        boolean hold = Boolean.TRUE.equals(in.onHold());
        if (customer.onHold() == hold) {
            throw new ApiException(CreditErrorCode.NOT_NEEDED, customer.name() + (hold ? " is already on hold" : " is not on hold"));
        }
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE sales.customers SET on_hold = :hold, hold_reason = :reason, updated_at = now(), updated_by = :user,
                       version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", customer.id()).addValue("hold", hold).addValue("reason", hold ? reason : null)
                .addValue("user", user));
        long event = event(customer.id(), hold ? "HOLD" : "RELEASE", reason, null, null);
        audit.record(hold ? "HOLD" : "RELEASE", "sales.customers", customer.id(), Map.of("onHold", !hold), Map.of("onHold", hold,
                "reason", reason, "creditEventId", event));
    }

    /** Change the credit limit (0 = cash only). The old and new limits are logged (BR-09). */
    @Transactional
    public void changeLimit(String customerCode, LimitInput in) {
        BigDecimal limit = in.creditLimit();
        if (limit.signum() < 0 || limit.compareTo(MAX_LIMIT) > 0 || limit.stripTrailingZeros().scale() > 2) {
            throw new ApiException(CreditErrorCode.INVALID_LIMIT, "The credit limit must be between 0 and "
                    + MAX_LIMIT.toPlainString() + " LKR, in cents at most", Map.of("field", "creditLimit"));
        }
        String reason = reason(in.reason(), "reason");
        CustomerRef customer = lockCustomer(customerCode);
        BigDecimal from = customer.creditLimit() == null ? BigDecimal.ZERO : customer.creditLimit();
        BigDecimal to = limit.setScale(2, RoundingMode.HALF_UP);
        if (from.compareTo(to) == 0) {
            throw new ApiException(CreditErrorCode.NOT_NEEDED, "The credit limit is already " + to.toPlainString() + " LKR",
                    Map.of("field", "creditLimit"));
        }
        jdbc.update("""
                UPDATE sales.customers SET credit_limit = :limit, updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", customer.id()).addValue("limit", to).addValue("user", CurrentUser.idOrNull()));
        long event = event(customer.id(), "LIMIT", reason, from, to);
        audit.record("UPDATE", "sales.customers", customer.id(), Map.of("creditLimit", from),
                Map.of("creditLimit", to, "reason", reason, "creditEventId", event));
    }

    /** E-mail the customer a payment reminder with what they owe, and log it. */
    @Transactional
    public void remind(String customerCode, String note) {
        CustomerRef ref = ledger.customerRef(customerCode);
        Map<String, Object> c = jdbc.queryForMap("SELECT COALESCE(name, customer_code) AS name, contact_name, email FROM sales.customers "
                + "WHERE id = :id", new MapSqlParameterSource("id", ref.id()));
        String email = c.get("email") == null ? null : c.get("email").toString().trim();
        if (email == null || email.isEmpty()) {
            throw new ApiException(CreditErrorCode.NO_EMAIL, ref.name() + " has no e-mail address for reminders");
        }
        String extra = note == null || note.isBlank() ? null : note.trim();
        mailer.sendAfterCommit(email, "Payment reminder from TimberTrack", reminderText(ref.id(), (String) c.get("contact_name"),
                (String) c.get("name"), extra));
        long event = event(ref.id(), "REMINDER", "Payment reminder sent to " + email + (extra == null ? "" : ": " + extra), null, null);
        audit.record("REMIND", "sales.customers", ref.id(), null, Map.of("to", email, "creditEventId", event));
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    private String reminderText(long customerId, String contact, String name, String note) {
        LocalDate today = CompanyClock.today();
        List<String> lines = jdbc.query("""
                SELECT i.invoice_no, i.due_date,
                       GREATEST(0, COALESCE(i.total, 0)
                         - COALESCE((SELECT sum(a.amount) FROM sales.payment_allocations a JOIN sales.payments p ON p.id = a.payment_id
                                      WHERE a.invoice_id = i.id AND p.status = 'CLEARED'), 0)
                         - COALESCE((SELECT sum(cn.amount) FROM sales.credit_notes cn
                                      WHERE cn.invoice_id = i.id AND cn.status = 'APPROVED'), 0)) AS balance
                  FROM sales.invoices i
                 WHERE i.customer_id = :customer AND i.status = 'ISSUED'
                 ORDER BY i.due_date, i.id
                """, new MapSqlParameterSource("customer", customerId), (rs, n) -> {
                    BigDecimal balance = rs.getBigDecimal("balance");
                    if (balance.signum() <= 0) {
                        return null;
                    }
                    LocalDate due = rs.getDate("due_date") == null ? null : rs.getDate("due_date").toLocalDate();
                    String when = due == null ? "" : (due.isBefore(today) ? ", overdue since " : ", due ") + due;
                    return "- " + rs.getString("invoice_no") + ": LKR " + lkr(balance) + when;
                }).stream().filter(Objects::nonNull).toList();
        Position p = position(customerId, null);
        StringBuilder text = new StringBuilder("Dear ").append(contact == null || contact.isBlank() ? name : contact).append(",\n\n")
                .append("Our records show LKR ").append(lkr(p.outstanding())).append(" outstanding on the account of ").append(name)
                .append(".\n");
        if (!lines.isEmpty()) {
            text.append("\nOpen invoices:\n").append(String.join("\n", lines)).append("\n");
        }
        if (note != null) {
            text.append("\n").append(note).append("\n");
        }
        return text.append("\nPlease arrange payment, or contact us if you have already paid.\n\nThank you,\nTimberTrack accounts")
                .toString();
    }

    private Position position(long customerId, Long skipOrderId) {
        List<Position> rows = jdbc.query(POSITION, new MapSqlParameterSource("customer", customerId).addValue("skip", skipOrderId),
                (rs, n) -> new Position(rs.getBigDecimal("credit_limit"), rs.getBoolean("on_hold"), rs.getBigDecimal("outstanding"),
                        rs.getBigDecimal("uninvoiced")));
        if (rows.isEmpty()) {
            throw new NotFoundException("customer", customerId);
        }
        return rows.get(0);
    }

    private OrderRow order(long orderId) {
        List<OrderRow> rows = jdbc.query("""
                SELECT o.id, o.order_no, o.customer_id, o.status, COALESCE(o.amount_lkr, 0) AS amount,
                       EXISTS (SELECT 1 FROM sales.invoices i WHERE i.order_id = o.id AND i.status <> 'VOID') AS invoiced
                  FROM sales.sales_orders o WHERE o.id = :id
                """, new MapSqlParameterSource("id", orderId), this::orderRow);
        if (rows.isEmpty()) {
            throw new NotFoundException("order", orderId);
        }
        return rows.get(0);
    }

    private CustomerRef lockCustomer(String code) {
        CustomerRef ref = ledger.customerRef(code);
        return jdbc.query("""
                SELECT id, customer_code, COALESCE(name, customer_code) AS name, COALESCE(payment_terms_days, 30) AS terms,
                       credit_limit, on_hold
                  FROM sales.customers WHERE id = :id FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", ref.id()), (rs, n) -> new CustomerRef(rs.getLong("id"), rs.getString("customer_code"),
                rs.getString("name"), rs.getInt("terms"), rs.getBigDecimal("credit_limit"), rs.getBoolean("on_hold"))).get(0);
    }

    private CreditOverride override(long customerId, long id) {
        return ledger.ledger(customerId).overrides().stream().filter(o -> o.id().equals(String.valueOf(id))).findFirst()
                .orElseThrow(() -> new NotFoundException("credit override", id));
    }

    private long event(long customerId, String type, String note, BigDecimal from, BigDecimal to) {
        Long user = CurrentUser.idOrNull();
        return jdbc.queryForObject("""
                INSERT INTO sales.credit_events (customer_id, event, from_value, to_value, note, by_user, at, created_by, updated_by)
                VALUES (:customer, :event, :from, :to, :note, :user, now(), :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("customer", customerId).addValue("event", type)
                .addValue("from", from == null ? null : from.toPlainString()).addValue("to", to == null ? null : to.toPlainString())
                .addValue("note", note).addValue("user", user), Long.class);
    }

    private CreditEventView event(ResultSet rs, int n) throws SQLException {
        return new CreditEventView(String.valueOf(rs.getLong("id")), rs.getString("customer_code"), rs.getString("event"),
                rs.getTimestamp("at").toInstant(), rs.getString("by_name"), rs.getString("note"), number(rs.getString("from_value")),
                number(rs.getString("to_value")));
    }

    private OrderRow orderRow(ResultSet rs, int n) throws SQLException {
        return new OrderRow(rs.getLong("id"), rs.getString("order_no"), rs.getLong("customer_id"), rs.getString("status"),
                rs.getBigDecimal("amount"), rs.getBoolean("invoiced"));
    }

    private static String reason(String text, String field) {
        String why = text == null ? "" : text.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(CreditErrorCode.REASON_REQUIRED, "BR-09: give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", field, "min", REASON_MIN));
        }
        return why;
    }

    private static BigDecimal number(String text) {
        try {
            return text == null ? null : new BigDecimal(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String lkr(BigDecimal amount) {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.US);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(amount);
    }
}
