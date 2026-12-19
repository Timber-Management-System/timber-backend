package lk.timbertrack.reporting.fr50_permit_utilization.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaPermitView;
import lk.timbertrack.reporting.fr50_permit_utilization.api.dto.PermitUtilizationReport.Row;

/**
 * The utilisation forecast, the same as the frontend's utils/utilization.ts: the average felling rate since the permit
 * became valid, carried forward to its last day. Pure: no database, so it is easy to test.
 */
public final class PermitOutlook {

    public static final List<String> ORDER = List.of("RUNS_OUT_FIRST", "USED_UP", "UNDERUSED", "ON_TRACK", "CLOSED");
    public static final BigDecimal UNDERUSED_PERCENT = BigDecimal.valueOf(20);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private PermitOutlook() {
    }

    /** Rows that need someone to act first, then by how full the permit is. */
    public static List<Row> rows(List<QuotaPermitView> permits, List<FellingEntryView> entries, LocalDate today) {
        return permits.stream().map(p -> row(p, entries, today))
                .sorted(Comparator.comparingInt((Row r) -> ORDER.indexOf(r.outlook())).thenComparing(Row::usedPct, Comparator.reverseOrder()))
                .toList();
    }

    public static Row row(QuotaPermitView permit, List<FellingEntryView> entries, LocalDate today) {
        List<FellingEntryView> own = entries.stream().filter(e -> Objects.equals(e.permitId(), permit.id())).toList();
        List<FellingEntryView> approved = own.stream().filter(e -> "APPROVED".equals(e.status())).toList();
        BigDecimal allocated = nz(permit.allocatedM3());
        BigDecimal used = nz(permit.usedM3());
        BigDecimal remaining = allocated.subtract(used).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal usedPct = allocated.signum() > 0 ? used.multiply(HUNDRED).divide(allocated, 1, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(1);
        LocalDate until = permit.validUntil() == null ? today : permit.validUntil();
        LocalDate from = permit.validFrom() == null ? until : permit.validFrom();
        long daysLeft = ChronoUnit.DAYS.between(today, until);
        long elapsed = Math.max(1, ChronoUnit.DAYS.between(from, today.isBefore(until) ? today : until) + 1);
        BigDecimal rate = used.divide(BigDecimal.valueOf(elapsed), 3, RoundingMode.HALF_UP);
        BigDecimal projected = allocated.min(used.add(rate.multiply(BigDecimal.valueOf(Math.max(0, daysLeft))))).setScale(1, RoundingMode.HALF_UP);
        BigDecimal projectedUnused = allocated.subtract(projected).max(BigDecimal.ZERO).setScale(1, RoundingMode.HALF_UP);
        LocalDate lastFelling = approved.stream().map(FellingEntryView::fellingDate).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);

        String outlook;
        LocalDate runsOutOn = null;
        if (!"ACTIVE".equals(permit.status()) || daysLeft < 0) {
            outlook = "CLOSED";
        } else if (remaining.signum() <= 0) {
            outlook = "USED_UP";
        } else if (rate.signum() > 0 && remaining.divide(rate, 6, RoundingMode.HALF_UP).compareTo(BigDecimal.valueOf(daysLeft)) < 0) {
            outlook = "RUNS_OUT_FIRST";
            runsOutOn = today.plusDays(remaining.divide(rate, 0, RoundingMode.CEILING).longValueExact());
        } else if (allocated.signum() > 0 && projectedUnused.multiply(HUNDRED).divide(allocated, 6, RoundingMode.HALF_UP).compareTo(UNDERUSED_PERCENT) > 0) {
            outlook = "UNDERUSED";
        } else {
            outlook = "ON_TRACK";
        }
        return new Row(permit.id(), permit.reference(), permit.siteName(), permit.species(), permit.status(), permit.validFrom(), permit.validUntil(),
                allocated, used, usedPct, remaining, daysLeft, rate, projected, "CLOSED".equals(outlook) ? remaining : projectedUnused, runsOutOn,
                runsOutOn == null ? 0 : ChronoUnit.DAYS.between(runsOutOn, until), lastFelling, own.size() - approved.size(), outlook);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
