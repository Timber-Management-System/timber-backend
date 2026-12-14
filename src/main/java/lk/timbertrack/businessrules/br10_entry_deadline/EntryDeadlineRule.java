package lk.timbertrack.businessrules.br10_entry_deadline;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** BR-10 entry deadline: field work must be entered within N days (setting "entry.deadlineDays", default 3), and not in the future. */
public final class EntryDeadlineRule {

    public static final int DEFAULT_DEADLINE_DAYS = 3;

    private EntryDeadlineRule() {
    }

    public static void check(LocalDate workDate, LocalDate today, int deadlineDays) {
        if (workDate.isAfter(today)) {
            throw new BusinessRuleViolation(BusinessRuleCode.ENTRY_DEADLINE_PASSED, "the date " + workDate + " is in the future");
        }
        long days = ChronoUnit.DAYS.between(workDate, today);
        if (days > deadlineDays) {
            throw new BusinessRuleViolation(BusinessRuleCode.ENTRY_DEADLINE_PASSED,
                    "entries must be made within " + deadlineDays + " days (this one is " + days + " days old)");
        }
    }
}
