package lk.timbertrack.reporting.fr50_permit_utilization.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaPermitView;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiringDocumentView;

/**
 * FR-50 permit utilisation and expiry (the frontend's PermitReportData). permits, entries and documents are the same
 * records FR-06 and FR-07 serve, so this report and those screens always agree. rows is the server's utilisation and
 * outlook per permit, the same figures the CSV and PDF carry.
 */
public record PermitUtilizationReport(LocalDate asOf, List<QuotaPermitView> permits, List<FellingEntryView> entries,
        List<ExpiringDocumentView> documents, List<Row> rows) {

    /**
     * One permit. outlook: RUNS_OUT_FIRST (at this rate the quota runs out before the permit expires), USED_UP,
     * UNDERUSED (more than 20% will be left unused), ON_TRACK or CLOSED (not active, or past its last day).
     */
    public record Row(String permitId, String reference, String siteName, List<String> species, String status, LocalDate validFrom,
            LocalDate validUntil, BigDecimal allocatedM3, BigDecimal usedM3, BigDecimal usedPct, BigDecimal remainingM3, long daysLeft,
            BigDecimal ratePerDay, BigDecimal projectedM3, BigDecimal projectedUnusedM3, LocalDate runsOutOn, long daysEarly,
            LocalDate lastFelling, int blockedAttempts, String outlook) {
    }
}
