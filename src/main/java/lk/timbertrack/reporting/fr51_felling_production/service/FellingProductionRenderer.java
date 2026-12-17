package lk.timbertrack.reporting.fr51_felling_production.service;

import java.time.LocalDate;
import java.util.Map;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.fr51_felling_production.api.dto.FellingProductionReport;
import org.springframework.stereotype.Component;

/** FR-55 can schedule this report for a period (for example the previous week). */
@Component
public class FellingProductionRenderer implements ReportRenderer {

    private final FellingProductionService service;

    public FellingProductionRenderer(FellingProductionService service) {
        this.service = service;
    }

    @Override
    public String reportId() {
        return "felling-production";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        Map<String, String> period = Map.of("from", from.toString(), "to", to.toString());
        FellingProductionReport report = service.report(period);
        return ReportRenderer.of(service.file(format, period), report.felling().size() + report.runs().size());
    }
}
