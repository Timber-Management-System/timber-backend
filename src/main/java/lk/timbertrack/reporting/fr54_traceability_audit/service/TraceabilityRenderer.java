package lk.timbertrack.reporting.fr54_traceability_audit.service;

import java.time.LocalDate;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import org.springframework.stereotype.Component;

/** FR-55 can schedule the permit-to-sale reconciliation. It is a snapshot: the dates are ignored. */
@Component
public class TraceabilityRenderer implements ReportRenderer {

    private final TraceabilityAuditService service;

    public TraceabilityRenderer(TraceabilityAuditService service) {
        this.service = service;
    }

    @Override
    public String reportId() {
        return "traceability-audit";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        return ReportRenderer.of(service.file(format), service.data().rows().size());
    }
}
