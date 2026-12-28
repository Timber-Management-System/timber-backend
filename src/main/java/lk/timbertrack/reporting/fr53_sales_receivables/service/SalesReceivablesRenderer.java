package lk.timbertrack.reporting.fr53_sales_receivables.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.common.service.ReportTable;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import org.springframework.stereotype.Component;

/**
 * FR-55 can schedule this report: the invoices issued in the period with what has been paid and what is still open, as
 * on the frontend's "Export now". A snapshot (both dates are today) lists every invoice.
 */
@Component
public class SalesReceivablesRenderer implements ReportRenderer {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final SalesReceivablesService service;
    private final ReportExport export;

    public SalesReceivablesRenderer(SalesReceivablesService service, ReportExport export) {
        this.service = service;
        this.export = export;
    }

    @Override
    public String reportId() {
        return "sales-receivables";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        LocalDate today = CompanyClock.today();
        boolean snapshot = from.equals(today) && to.equals(today);
        SalesLedgerView ledger = service.report();
        Map<String, String> names = ledger.customers().stream()
                .collect(Collectors.toMap(SalesLedgerView.Customer::code, c -> Objects.toString(c.name(), c.code())));
        List<List<String>> rows = ledger.invoices().stream()
                .filter(i -> !"DRAFT".equals(i.status()))
                .filter(i -> snapshot || (i.issueDate() != null && !i.issueDate().isBefore(from) && !i.issueDate().isAfter(to)))
                .map(i -> row(i, ledger, names.getOrDefault(i.customerCode(), i.customerCode()), today))
                .toList();
        ReportTable table = new ReportTable("Invoices",
                List.of("Invoice", "Customer code", "Customer", "Issued", "Due", "Total LKR", "Paid LKR", "Balance LKR", "Status"),
                new float[] {14, 12, 20, 9, 9, 10, 10, 10, 8}, rows, "No invoices in this period.");
        String period = snapshot ? "As of " + today : from + " to " + to;
        return ReportRenderer.of(export.file(format, "sales-receivables", "Sales and receivables", period, List.of(table), Instant.now()),
                rows.size());
    }

    /** The same sums as the frontend's invoiceTotals, invoicePaid and invoiceBalance. */
    private static List<String> row(SalesLedgerView.Invoice invoice, SalesLedgerView ledger, String customer, LocalDate today) {
        BigDecimal subtotal = money(invoice.lines().stream()
                .map(l -> orZero(l.quantityM3()).multiply(orZero(l.unitPrice())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal total = subtotal.add(money(subtotal.multiply(invoice.taxRate()).divide(HUNDRED)));
        BigDecimal paid = money(ledger.payments().stream()
                .filter(p -> "CLEARED".equals(p.status()))
                .flatMap(p -> p.allocations().stream())
                .filter(a -> invoice.id().equals(a.invoiceId()))
                .map(SalesLedgerView.Allocation::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal credited = ledger.creditNotes().stream()
                .filter(c -> invoice.id().equals(c.invoiceId()) && "APPROVED".equals(c.status()))
                .map(SalesLedgerView.CreditNote::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean issued = "ISSUED".equals(invoice.status());
        BigDecimal balance = issued ? money(total.subtract(paid).subtract(credited).max(BigDecimal.ZERO)) : money(BigDecimal.ZERO);
        String status = !issued ? invoice.status()
                : balance.signum() <= 0 ? "PAID"
                : invoice.dueDate() != null && invoice.dueDate().isBefore(today) ? "OVERDUE"
                : balance.compareTo(total) < 0 ? "PART_PAID" : "UNPAID";
        return List.of(invoice.number(), invoice.customerCode(), customer, Objects.toString(invoice.issueDate(), ""),
                Objects.toString(invoice.dueDate(), ""),
                total.toPlainString(), paid.toPlainString(), balance.toPlainString(), status);
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
