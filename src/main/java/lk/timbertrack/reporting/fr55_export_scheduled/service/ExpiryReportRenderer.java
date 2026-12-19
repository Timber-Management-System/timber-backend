package lk.timbertrack.reporting.fr55_export_scheduled.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr07_expiry_alerts.service.ExpiryAlertService;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.common.service.ReportTable;
import org.springframework.stereotype.Component;

/**
 * The "expiry" report of the catalog: active licences and permits with their expiry date (FR-07), soonest first, as on
 * the frontend's "Export now". A snapshot: the dates are ignored.
 */
@Component
public class ExpiryReportRenderer implements ReportRenderer {

    private final ExpiryAlertService expiry;
    private final ReportExport export;

    public ExpiryReportRenderer(ExpiryAlertService expiry, ReportExport export) {
        this.expiry = expiry;
        this.export = export;
    }

    @Override
    public String reportId() {
        return "expiry";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        LocalDate today = CompanyClock.today();
        List<List<String>> rows = expiry.documents().stream().filter(d -> "ACTIVE".equals(d.status()) && d.expiresOn() != null)
                .map(d -> List.of(d.reference(), d.kind().replace('_', ' ').toLowerCase(Locale.ROOT), d.holder() == null ? "" : d.holder(),
                        d.expiresOn().toString(), String.valueOf(ChronoUnit.DAYS.between(today, d.expiresOn()))))
                .toList();
        ReportTable table = new ReportTable("Licence and permit expiry", List.of("Document", "Kind", "Holder", "Expires", "Days left"),
                new float[] {20, 18, 26, 14, 10}, rows, "No active licences or permits.");
        return ReportRenderer.of(export.file(format, "licence-permit-expiry", "Licence and permit expiry", "As of " + today, List.of(table),
                Instant.now()), rows.size());
    }
}
