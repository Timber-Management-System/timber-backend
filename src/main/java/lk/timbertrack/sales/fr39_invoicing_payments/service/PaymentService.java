package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentInput.AllocationInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Payment;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-39 payments (sequence diagram J "Record payment"): a receipt, spread over the customer's issued invoices. Cash,
 * bank transfers and cards are cleared at once; a cheque stays PENDING_CLEARANCE and does not reduce what the customer
 * owes until it is cleared, or BOUNCED (the invoices stay open). Payments are never deleted (BR-09).
 */
@Service
public class PaymentService {

    public static final String TABLE = "sales.payments";

    private record PaymentRow(long id, String status) {
    }

    private record InvoiceRow(long id, String number, long customerId, String status, BigDecimal balance) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final SalesLedgerService ledger;

    public PaymentService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, SalesLedgerService ledger) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.ledger = ledger;
    }

    /** Record a payment and allocate it to invoices. Part of it may stay unallocated on the customer's account. */
    @Transactional
    public Payment record(PaymentInput in) {
        CustomerRef customer = ledger.customerRef(in.customerCode());
        if (in.date().isAfter(CompanyClock.today())) {
            throw InvoiceService.invalid("date", "The payment date can't be in the future");
        }
        String reference = in.reference() == null || in.reference().isBlank() ? null : in.reference().trim();
        if (!"CASH".equals(in.method()) && reference == null) {
            throw new ApiException(InvoicingErrorCode.REFERENCE_REQUIRED, "A " + in.method() + " payment needs a reference",
                    Map.of("field", "reference"));
        }
        BigDecimal amount = in.amount().setScale(2, RoundingMode.HALF_UP);

        // Rows of zero are what the dialog shows for invoices the payment does not reach: skipped.
        Map<Long, BigDecimal> wanted = new LinkedHashMap<>();
        for (AllocationInput a : in.allocations() == null ? List.<AllocationInput>of() : in.allocations()) {
            if (a.amount().signum() == 0) {
                continue;
            }
            long invoiceId = invoiceId(a.invoiceId());
            if (wanted.put(invoiceId, a.amount().setScale(2, RoundingMode.HALF_UP)) != null) {
                throw InvoiceService.invalid("allocations", "Invoice " + a.invoiceId() + " is listed twice");
            }
        }
        BigDecimal allocated = wanted.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (allocated.compareTo(amount) > 0) {
            throw new ApiException(InvoicingErrorCode.OVER_ALLOCATED,
                    "Allocations of " + allocated.toPlainString() + " are more than the payment of " + amount.toPlainString(),
                    Map.of("field", "allocations"));
        }
        for (Map.Entry<Long, BigDecimal> a : wanted.entrySet()) {
            InvoiceRow invoice = lockInvoice(a.getKey());
            if (invoice.customerId() != customer.id() || !"ISSUED".equals(invoice.status())) {
                throw new ApiException(InvoicingErrorCode.ALLOCATION_EXCEEDS_BALANCE,
                        "Invoice " + invoice.number() + " is not an open invoice of this customer",
                        Map.of("field", "allocations", "invoiceId", String.valueOf(invoice.id())));
            }
            if (a.getValue().compareTo(invoice.balance()) > 0) {
                throw new ApiException(InvoicingErrorCode.ALLOCATION_EXCEEDS_BALANCE,
                        "Invoice " + invoice.number() + " only has " + invoice.balance().toPlainString() + " LKR left to pay",
                        Map.of("field", "allocations", "invoiceId", String.valueOf(invoice.id()), "balance", invoice.balance()));
            }
        }

        boolean cheque = "CHEQUE".equals(in.method());
        Long user = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.payments (receipt_no, customer_id, paid_on, amount, method, reference, status, unallocated,
                                            cleared_at, cleared_by, created_by, updated_by)
                VALUES (:no, :customer, :date, :amount, :method, :reference, :status, :unallocated,
                        CASE WHEN :cleared THEN now() END, CASE WHEN :cleared THEN CAST(:user AS bigint) END, :user, :user)
                RETURNING id
                """, new MapSqlParameterSource().addValue("no", references.next("RCT")).addValue("customer", customer.id())
                .addValue("date", in.date()).addValue("amount", amount).addValue("method", in.method()).addValue("reference", reference)
                .addValue("status", cheque ? "PENDING_CLEARANCE" : "CLEARED").addValue("unallocated", amount.subtract(allocated))
                .addValue("cleared", !cheque).addValue("user", user), Long.class);
        for (Map.Entry<Long, BigDecimal> a : wanted.entrySet()) {
            jdbc.update("""
                    INSERT INTO sales.payment_allocations (payment_id, invoice_id, amount, allocated_at, created_by, updated_by)
                    VALUES (:payment, :invoice, :amount, now(), :user, :user)
                    """, new MapSqlParameterSource().addValue("payment", id).addValue("invoice", a.getKey())
                    .addValue("amount", a.getValue()).addValue("user", user));
        }
        refreshPaid(id);
        Payment saved = ledger.payment(id);
        audit.record("CREATE", TABLE, id, null, saved);
        return saved;
    }

    /** The bank cleared the cheque: it now counts towards the invoices it was allocated to. */
    @Transactional
    public Payment clear(long id) {
        return settle(id, "CLEARED", "CLEAR");
    }

    /** The cheque bounced: the invoices stay open, and the allocations no longer count. */
    @Transactional
    public Payment bounce(long id) {
        return settle(id, "BOUNCED", "BOUNCE");
    }

    private Payment settle(long id, String status, String action) {
        List<PaymentRow> rows = jdbc.query("SELECT id, status FROM sales.payments WHERE id = :id FOR NO KEY UPDATE",
                new MapSqlParameterSource("id", id), (rs, n) -> new PaymentRow(rs.getLong("id"), rs.getString("status")));
        if (rows.isEmpty()) {
            throw new NotFoundException("payment", id);
        }
        if (!"PENDING_CLEARANCE".equals(rows.get(0).status())) {
            throw new ApiException(InvoicingErrorCode.NOT_EDITABLE,
                    "Only a payment waiting for clearance is cleared or bounced; this one is " + rows.get(0).status());
        }
        Payment before = ledger.payment(id);
        String stamp = "CLEARED".equals(status) ? "cleared" : "bounced";
        jdbc.update("""
                UPDATE sales.payments
                   SET status = :status, %1$s_at = now(), %1$s_by = :user, updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """.formatted(stamp), new MapSqlParameterSource("id", id).addValue("status", status).addValue("user", CurrentUser.idOrNull()));
        refreshPaid(id);
        Payment after = ledger.payment(id);
        audit.record(action, TABLE, id, before, after);
        return after;
    }

    /**
     * The invoice with what is still owed. Pending cheques are counted as well as cleared payments, so a cheque that has
     * not cleared yet can't be paid a second time; approved credit notes reduce the balance too.
     */
    private InvoiceRow lockInvoice(long id) {
        List<InvoiceRow> rows = jdbc.query("""
                SELECT i.id, i.invoice_no, i.customer_id, i.status,
                       COALESCE(i.total, 0)
                         - COALESCE((SELECT sum(a.amount) FROM sales.payment_allocations a JOIN sales.payments p ON p.id = a.payment_id
                                      WHERE a.invoice_id = i.id AND p.status <> 'BOUNCED'), 0)
                         - COALESCE((SELECT sum(cn.amount) FROM sales.credit_notes cn
                                      WHERE cn.invoice_id = i.id AND cn.status = 'APPROVED'), 0) AS balance
                  FROM sales.invoices i
                 WHERE i.id = :id
                   FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", id), (rs, n) -> new InvoiceRow(rs.getLong("id"), rs.getString("invoice_no"),
                rs.getLong("customer_id"), rs.getString("status"), rs.getBigDecimal("balance").max(BigDecimal.ZERO)));
        if (rows.isEmpty()) {
            throw new ApiException(InvoicingErrorCode.ALLOCATION_EXCEEDS_BALANCE, "No invoice " + id,
                    Map.of("field", "allocations", "invoiceId", String.valueOf(id)));
        }
        return rows.get(0);
    }

    /** invoices.paid_total = cleared payments allocated to each invoice the payment touches (reports read it). */
    private void refreshPaid(long paymentId) {
        jdbc.update("""
                UPDATE sales.invoices i
                   SET paid_total = COALESCE((SELECT sum(a.amount) FROM sales.payment_allocations a
                                                JOIN sales.payments p ON p.id = a.payment_id
                                               WHERE a.invoice_id = i.id AND p.status = 'CLEARED'), 0),
                       updated_at = now()
                 WHERE i.id IN (SELECT invoice_id FROM sales.payment_allocations WHERE payment_id = :payment)
                """, new MapSqlParameterSource("payment", paymentId));
    }

    private static long invoiceId(String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(InvoicingErrorCode.ALLOCATION_EXCEEDS_BALANCE, "No invoice " + text,
                    Map.of("field", "allocations", "invoiceId", text));
        }
    }
}
