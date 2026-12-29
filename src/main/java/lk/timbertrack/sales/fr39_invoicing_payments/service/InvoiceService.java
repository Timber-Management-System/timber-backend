package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.TaxRateService;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Invoice;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-39 invoices (sequence diagram H "Generate invoice"). DRAFT → ISSUED (totals fixed from then on) or VOID with a
 * reason; never deleted or edited once issued (BR-09): an issued invoice is corrected with a credit note (FR-41). VAT
 * is the approved tax rate in force on the invoice date (FR-57). The due date is the issue date plus the customer's payment terms.
 */
@Service
public class InvoiceService {

    public static final String TABLE = "sales.invoices";
    /** BR-09: same minimum as the frontend (ADJUSTMENT_REASON_MIN). */
    public static final int REASON_MIN = 10;
    /** VAT % when the finance settings have none. */
    public static final BigDecimal DEFAULT_VAT = new BigDecimal("18");
    /** Order statuses that can be invoiced. */
    public static final Set<String> INVOICEABLE = Set.of("READY", "DISPATCHED", "DELIVERED");

    private record OrderRow(long id, long customerId, String status, String orderNo) {
    }

    private record InvoiceRow(long id, String status, long customerId, int termsDays) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final SalesLedgerService ledger;
    private final TaxRateService taxRates;

    public InvoiceService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, SalesLedgerService ledger,
            TaxRateService taxRates) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.ledger = ledger;
        this.taxRates = taxRates;
    }

    /** VAT % for invoices issued today. */
    @Transactional(readOnly = true)
    public BigDecimal vatRate() {
        return vatRateOn(CompanyClock.today());
    }

    /** The FR-57 rate in force that day; before the first one, the "finance" setting (vatRatePct). */
    private BigDecimal vatRateOn(LocalDate day) {
        return taxRates.vatRateOn(day).orElseGet(this::settingsVatRate);
    }

    private BigDecimal settingsVatRate() {
        List<BigDecimal> rate = jdbc.query("""
                SELECT ("values"->>'vatRatePct')::numeric AS rate FROM admin.system_settings WHERE section = 'finance'
                """, new MapSqlParameterSource(), (rs, n) -> rs.getBigDecimal("rate"));
        return rate.isEmpty() || rate.get(0) == null ? DEFAULT_VAT : rate.get(0);
    }

    /** Generate an invoice (with VAT). {@code issue} issues it straight away; otherwise it stays a draft. */
    @Transactional
    public Invoice create(InvoiceInput in) {
        CustomerRef customer = ledger.customerRef(in.customerCode());
        LocalDate today = CompanyClock.today();
        if (in.issueDate().isAfter(today)) {
            throw invalid("issueDate", "The invoice date can't be in the future");
        }
        if (in.issueDate().isBefore(today.minusYears(1))) {
            throw invalid("issueDate", "The invoice date can't be more than a year ago");
        }
        Long orderId = null;
        Long dispatchId = null;
        if (in.orderRef() != null && !in.orderRef().isBlank()) {
            OrderRow order = order(in.orderRef().trim());
            if (order.customerId() != customer.id()) {
                throw new ApiException(InvoicingErrorCode.ORDER_CUSTOMER_MISMATCH, "Order " + order.orderNo() + " belongs to another customer",
                        Map.of("field", "orderRef"));
            }
            if (!INVOICEABLE.contains(order.status())) {
                throw new ApiException(InvoicingErrorCode.ORDER_NOT_READY,
                        "Order " + order.orderNo() + " is " + order.status() + "; only ready, dispatched or delivered orders are invoiced",
                        Map.of("field", "orderRef"));
            }
            Integer open = jdbc.queryForObject("SELECT count(*) FROM sales.invoices WHERE order_id = :id AND status <> 'VOID'",
                    new MapSqlParameterSource("id", order.id()), Integer.class);
            if (open != null && open > 0) {
                throw new ApiException(InvoicingErrorCode.ORDER_ALREADY_INVOICED, "Order " + order.orderNo() + " is already invoiced",
                        Map.of("field", "orderRef"));
            }
            orderId = order.id();
            dispatchId = jdbc.query("""
                    SELECT id FROM sales.dispatches WHERE order_id = :id AND status <> 'CANCELLED'
                     ORDER BY dispatch_date DESC NULLS LAST, id DESC LIMIT 1
                    """, new MapSqlParameterSource("id", order.id()), (rs, n) -> rs.getLong("id")).stream().findFirst().orElse(null);
        }

        BigDecimal rate = vatRateOn(in.issueDate());
        // Same sums as the frontend's invoiceTotals: lines added exactly, then rounded to cents.
        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceLineInput line : in.lines()) {
            subtotal = subtotal.add(line.quantityM3().multiply(line.unitPrice()));
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        Long user = CurrentUser.idOrNull();
        String number = references.next("INV");
        MapSqlParameterSource p = new MapSqlParameterSource().addValue("no", number).addValue("customer", customer.id())
                .addValue("order", orderId).addValue("dispatch", dispatchId).addValue("issued", in.issueDate())
                .addValue("due", in.issueDate().plusDays(customer.termsDays())).addValue("subtotal", subtotal).addValue("tax", tax)
                .addValue("total", subtotal.add(tax)).addValue("rate", rate).addValue("status", in.issue() ? "ISSUED" : "DRAFT")
                .addValue("user", user);
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, order_id, dispatch_id, issue_date, due_date, subtotal, tax_total, total,
                                            tax_rate, status, issued_at, issued_by, created_by, updated_by)
                VALUES (:no, :customer, :order, :dispatch, :issued, :due, :subtotal, :tax, :total, :rate, :status,
                        CASE WHEN :status = 'ISSUED' THEN now() END, CASE WHEN :status = 'ISSUED' THEN CAST(:user AS bigint) END, :user, :user)
                RETURNING id
                """, p, Long.class);
        for (InvoiceLineInput line : in.lines()) {
            jdbc.update("""
                    INSERT INTO sales.invoice_lines (invoice_id, species_id, species_name, grade, description, quantity_m3, unit_price,
                                                     tax_rate, line_total, created_by, updated_by)
                    VALUES (:invoice, (SELECT s.id FROM admin.species s
                                        WHERE lower(s.common_name) = lower(:species) OR upper(s.code) = upper(:species)
                                        ORDER BY s.id LIMIT 1),
                            :species, :grade, :description, :qty, :price, :rate, :total, :user, :user)
                    """, new MapSqlParameterSource().addValue("invoice", id).addValue("species", blankToNull(line.species()))
                    .addValue("grade", blankToNull(line.grade())).addValue("description", line.description().trim())
                    .addValue("qty", line.quantityM3()).addValue("price", line.unitPrice()).addValue("rate", rate)
                    .addValue("total", lineTotal(line)).addValue("user", user));
        }
        Invoice saved = ledger.invoice(id);
        audit.record(in.issue() ? "ISSUE" : "CREATE", TABLE, id, null, saved);
        return saved;
    }

    /** Issue a draft: dated today and due after the customer's terms. From now on it is only voided or credited. */
    @Transactional
    public Invoice issue(long id) {
        InvoiceRow row = lock(id);
        if (!"DRAFT".equals(row.status())) {
            throw new ApiException(InvoicingErrorCode.NOT_EDITABLE, "Only a draft invoice is issued; this one is " + row.status());
        }
        Invoice before = ledger.invoice(id);
        LocalDate today = CompanyClock.today();
        jdbc.update("""
                UPDATE sales.invoices
                   SET status = 'ISSUED', issue_date = :today, due_date = :due, issued_at = now(), issued_by = :user,
                       updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", id).addValue("today", today).addValue("due", today.plusDays(row.termsDays()))
                .addValue("user", CurrentUser.idOrNull()));
        Invoice after = ledger.invoice(id);
        audit.record("ISSUE", TABLE, id, before, after);
        return after;
    }

    /**
     * Void a draft or issued invoice that nothing has been paid or credited against, with a reason (BR-09: kept, never
     * deleted). Its order can then be invoiced again.
     */
    @Transactional
    public Invoice voidInvoice(long id, String reason) {
        String why = reason == null ? "" : reason.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(InvoicingErrorCode.REASON_REQUIRED, "BR-09: give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason", "min", REASON_MIN));
        }
        InvoiceRow row = lock(id);
        if ("VOID".equals(row.status())) {
            throw new ApiException(InvoicingErrorCode.NOT_EDITABLE, "The invoice is already void");
        }
        MapSqlParameterSource p = new MapSqlParameterSource("id", id);
        Integer paid = jdbc.queryForObject("""
                SELECT count(*) FROM sales.payment_allocations a JOIN sales.payments pm ON pm.id = a.payment_id
                 WHERE a.invoice_id = :id AND a.amount > 0 AND pm.status <> 'BOUNCED'
                """, p, Integer.class);
        if (paid != null && paid > 0) {
            throw new ApiException(InvoicingErrorCode.HAS_PAYMENTS,
                    "Payments are allocated to this invoice; correct it with a credit note instead");
        }
        Integer credited = jdbc.queryForObject("SELECT count(*) FROM sales.credit_notes WHERE invoice_id = :id AND status <> 'VOID'", p,
                Integer.class);
        if (credited != null && credited > 0) {
            throw new ApiException(InvoicingErrorCode.HAS_CREDIT_NOTES, "This invoice has credit notes, so it can't be voided");
        }
        Invoice before = ledger.invoice(id);
        jdbc.update("""
                UPDATE sales.invoices
                   SET status = 'VOID', void_reason = :reason, voided_at = now(), voided_by = :user,
                       updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """, p.addValue("reason", why).addValue("user", CurrentUser.idOrNull()));
        Invoice after = ledger.invoice(id);
        audit.record("VOID", TABLE, id, before, after);
        return after;
    }

    private InvoiceRow lock(long id) {
        List<InvoiceRow> rows = jdbc.query("""
                SELECT i.id, i.status, i.customer_id, COALESCE(c.payment_terms_days, %d) AS terms
                  FROM sales.invoices i JOIN sales.customers c ON c.id = i.customer_id
                 WHERE i.id = :id
                   FOR NO KEY UPDATE OF i
                """.formatted(SalesLedgerService.DEFAULT_TERMS_DAYS), new MapSqlParameterSource("id", id),
                (rs, n) -> new InvoiceRow(rs.getLong("id"), rs.getString("status"), rs.getLong("customer_id"), rs.getInt("terms")));
        if (rows.isEmpty()) {
            throw new NotFoundException("invoice", id);
        }
        return rows.get(0);
    }

    private OrderRow order(String ref) {
        List<OrderRow> rows = jdbc.query("""
                SELECT id, customer_id, status, order_no FROM sales.sales_orders WHERE upper(order_no) = upper(:ref) FOR NO KEY UPDATE
                """, new MapSqlParameterSource("ref", ref),
                (rs, n) -> new OrderRow(rs.getLong("id"), rs.getLong("customer_id"), rs.getString("status"), rs.getString("order_no")));
        if (rows.isEmpty()) {
            throw new ApiException(InvoicingErrorCode.UNKNOWN_ORDER, "No order " + ref, Map.of("field", "orderRef"));
        }
        return rows.get(0);
    }

    private static BigDecimal lineTotal(InvoiceLineInput line) {
        return line.quantityM3().multiply(line.unitPrice()).setScale(2, RoundingMode.HALF_UP);
    }

    static ApiException invalid(String field, String message) {
        return new ApiException(InvoicingErrorCode.INVALID_INPUT, message, Map.of("field", field));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
