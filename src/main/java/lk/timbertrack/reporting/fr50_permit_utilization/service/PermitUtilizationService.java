package lk.timbertrack.reporting.fr50_permit_utilization.service;

import static lk.timbertrack.reporting.common.service.ReportExport.num;
import static lk.timbertrack.reporting.common.service.ReportExport.text;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaPermitView;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaService;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiringDocumentView;
import lk.timbertrack.licence.fr07_expiry_alerts.service.ExpiryAlertService;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportTable;
import lk.timbertrack.reporting.fr50_permit_utilization.api.dto.PermitUtilizationReport;
import lk.timbertrack.reporting.fr50_permit_utilization.api.dto.PermitUtilizationReport.Row;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-50 permit utilisation and expiry report. Read-only: the permits and felling entries come from the FR-06 quota
 * service and the documents from the FR-07 expiry service, so the report always agrees with those screens.
 */
@Service
public class PermitUtilizationService {

    /** Documents that expire within this many days are listed in the CSV and PDF. */
    public static final int EXPIRY_WINDOW_DAYS = 90;

    private final QuotaService quota;
    private final ExpiryAlertService expiry;
    private final ReportExport export;

    public PermitUtilizationService(QuotaService quota, ExpiryAlertService expiry, ReportExport export) {
        this.quota = quota;
        this.expiry = expiry;
        this.export = export;
    }

    /** GET /reports/permit-utilization (JSON). */
    @Transactional(readOnly = true)
    public PermitUtilizationReport report() {
        LocalDate today = CompanyClock.today();
        List<QuotaPermitView> permits = all(page -> quota.permits(page, null));
        List<FellingEntryView> entries = all(page -> quota.allEntries(page, null, null));
        List<ExpiringDocumentView> documents = expiry.documents();
        return new PermitUtilizationReport(today, permits, entries, documents, PermitOutlook.rows(permits, entries, today));
    }

    /** GET /reports/permit-utilization?format=csv|pdf: the utilisation table and the documents expiring within 90 days. */
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> file(ReportExport.Format format) {
        PermitUtilizationReport report = report();
        List<List<String>> permitRows = report.rows().stream().map(r -> List.of(r.reference(), text(r.siteName()),
                String.join(", ", r.species() == null ? List.of() : r.species()), r.status(), text(r.validFrom()), text(r.validUntil()),
                num(r.allocatedM3()), num(r.usedM3()), num(r.usedPct()), num(r.remainingM3()), String.valueOf(r.daysLeft()), num(r.ratePerDay()),
                num(r.projectedUnusedM3()), text(r.runsOutOn()), String.valueOf(r.blockedAttempts()), text(r.lastFelling()),
                r.outlook().replace('_', ' ').toLowerCase())).toList();
        LocalDate today = report.asOf();
        List<List<String>> documentRows = report.documents().stream()
                .filter(d -> "ACTIVE".equals(d.status()) && d.expiresOn() != null && !d.expiresOn().isAfter(today.plusDays(EXPIRY_WINDOW_DAYS)))
                .map(d -> List.of(text(d.reference()), d.kind().replace('_', ' ').toLowerCase(), text(d.issuedOn()), text(d.expiresOn()),
                        String.valueOf(ChronoUnit.DAYS.between(today, d.expiresOn()))))
                .toList();
        List<ReportTable> tables = List.of(
                new ReportTable("Permit utilisation", List.of("Permit", "Site", "Species", "Status", "Valid from", "Valid until", "Allocated m³",
                        "Used m³", "Used %", "Remaining m³", "Days left", "m³ per day", "Projected unused m³", "Runs out on", "Blocked attempts",
                        "Last felling", "Outlook"),
                        new float[] {8, 10, 10, 6, 7, 7, 6, 6, 5, 6, 5, 5, 6, 7, 5, 7, 8}, permitRows, "No approved permits."),
                new ReportTable("Licences and permits expiring within " + EXPIRY_WINDOW_DAYS + " days",
                        List.of("Document", "Kind", "Issued", "Expires", "Days left"), new float[] {20, 20, 15, 15, 10}, documentRows,
                        "Nothing expires in the next " + EXPIRY_WINDOW_DAYS + " days."));
        return export.file(format, "permit-utilisation", "Permit utilisation and expiry", "As of " + today, tables, Instant.now());
    }

    /** Every page of a paged FR-06 list. */
    private static <T> List<T> all(Function<PageQuery, PageResponse<T>> load) {
        List<T> out = new ArrayList<>();
        for (int page = 1; ; page++) {
            PageResponse<T> next = load.apply(new PageQuery(page, PageQuery.MAX_SIZE, null, null));
            out.addAll(next.items());
            if (next.items().size() < PageQuery.MAX_SIZE || out.size() >= next.totalItems()) {
                return out;
            }
        }
    }
}
