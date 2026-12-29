package lk.timbertrack.reporting.fr50_permit_utilization.service;

import java.time.LocalDate;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import org.springframework.stereotype.Component;

/** FR-55 can schedule this report. It is a snapshot: the dates are ignored. */
@Component
public class PermitUtilizationRenderer implements ReportRenderer {

    private final PermitUtilizationService service;

    public PermitUtilizationRenderer(PermitUtilizationService service) {
        this.service = service;
    }

    @Override
    public String reportId() {
        return "permit-utilization";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        return ReportRenderer.of(service.file(format), service.report().rows().size());
    }
}
