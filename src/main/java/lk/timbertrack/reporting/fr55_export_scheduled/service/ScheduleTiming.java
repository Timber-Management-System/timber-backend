package lk.timbertrack.reporting.fr55_export_scheduled.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import lk.timbertrack.core.time.CompanyClock;

/** When a schedule runs and which dates a run covers (the frontend's utils/schedule.ts). Pure, so it is easy to test. */
public final class ScheduleTiming {

    public static final int MAX_RECIPIENTS = 10;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@,;]+@[^\\s@,;]+\\.[^\\s@,;]+$");

    private ScheduleTiming() {
    }

    public record Recipients(List<String> valid, List<String> invalid) {
    }

    /** Splits "a@x.lk, b@y.lk; c@z.lk" into unique lower-case addresses, and the ones that are not addresses. */
    public static Recipients recipients(String text) {
        Set<String> unique = new LinkedHashSet<>();
        for (String part : (text == null ? "" : text).split("[,;\\s]+")) {
            if (!part.isBlank()) {
                unique.add(part.trim().toLowerCase(Locale.ROOT));
            }
        }
        List<String> valid = new ArrayList<>();
        List<String> invalid = new ArrayList<>();
        unique.forEach(a -> (EMAIL.matcher(a).matches() ? valid : invalid).add(a));
        return new Recipients(valid, invalid);
    }

    /** The first run strictly after {@code after} (company time zone). */
    public static Instant next(String frequency, int day, LocalTime time, ZonedDateTime after) {
        ZonedDateTime local = after.withZoneSameInstant(CompanyClock.ZONE);
        for (int i = 0; i <= 62; i++) {
            LocalDate date = local.toLocalDate().plusDays(i);
            boolean matches = switch (frequency) {
                case "WEEKLY" -> date.getDayOfWeek().getValue() == day;
                case "MONTHLY" -> date.getDayOfMonth() == day;
                default -> true;
            };
            ZonedDateTime at = date.atTime(time).atZone(CompanyClock.ZONE);
            if (matches && at.isAfter(local)) {
                return at.toInstant();
            }
        }
        throw new IllegalArgumentException("no next run for " + frequency + " " + day);
    }

    /** The next run from now; a run at this very minute counts as next. */
    public static Instant nextFromNow(String frequency, int day, LocalTime time) {
        return next(frequency, day, time, ZonedDateTime.now(CompanyClock.ZONE).truncatedTo(ChronoUnit.MINUTES).minusNanos(1));
    }

    /** The dates a run on runDate covers. SNAPSHOT = the state on the run date. */
    public static LocalDate[] coverage(String coverage, LocalDate runDate) {
        return switch (coverage) {
            case "PREVIOUS_DAY" -> new LocalDate[] {runDate.minusDays(1), runDate.minusDays(1)};
            case "PREVIOUS_WEEK" -> {
                LocalDate monday = runDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
                yield new LocalDate[] {monday, monday.plusDays(6)};
            }
            case "PREVIOUS_MONTH" -> {
                LocalDate first = runDate.withDayOfMonth(1).minusMonths(1);
                yield new LocalDate[] {first, first.with(TemporalAdjusters.lastDayOfMonth())};
            }
            default -> new LocalDate[] {runDate, runDate};
        };
    }
}
