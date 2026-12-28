package lk.timbertrack.finance.fr49_profitability.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.common.service.ReportTable;
import org.springframework.stereotype.Component;

/**
 * FR-55 can schedule this report: revenue, cost and margin of each invoice line issued in the period. A snapshot (both
 * dates are today) lists every line the screen has. Only {@link ProfitAccess} readers may schedule or open it.
 */
@Component
public class ProfitabilityRenderer implements ReportRenderer {

    private final ProfitabilityService service;
    private final ReportExport export;

    public ProfitabilityRenderer(ProfitabilityService service, ReportExport export) {
        this.service = service;
        this.export = export;
    }

    @Override
    public String reportId() {
        return "profitability";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        LocalDate today = CompanyClock.today();
        boolean snapshot = from.equals(today) && to.equals(today);
        List<List<String>> rows = service.data().lines().stream()
                .filter(l -> snapshot || !(l.issueDate().isBefore(from) || l.issueDate().isAfter(to)))
                .map(ProfitabilityRenderer::row)
                .toList();
        ReportTable table = new ReportTable("Margin by invoice line",
                List.of("Invoice", "Date", "Customer", "Product", "Site", "m3", "Revenue LKR", "Cost LKR", "Margin LKR", "Margin %"),
                new float[] {13, 9, 16, 18, 13, 6, 9, 9, 9, 7}, rows, "No sales in this period.");
        String period = snapshot ? "As of " + today : from + " to " + to;
        return ReportRenderer.of(export.file(format, "profitability", "Profitability", period, List.of(table), Instant.now()),
                rows.size());
    }

    private static List<String> row(ProfitabilityData.Line line) {
        BigDecimal margin = line.revenue().subtract(line.cost());
        String percent = line.revenue().signum() > 0
                ? margin.multiply(BigDecimal.valueOf(100)).divide(line.revenue(), 1, RoundingMode.HALF_UP).toPlainString()
                : "0.0";
        return List.of(line.invoiceNumber(), line.issueDate().toString(), line.customerName(), line.product(), line.site(),
                line.m3().toPlainString(), line.revenue().toPlainString(), line.cost().toPlainString(), margin.toPlainString(), percent);
    }
}
