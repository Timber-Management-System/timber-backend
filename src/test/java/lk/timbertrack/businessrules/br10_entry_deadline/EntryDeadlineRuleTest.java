package lk.timbertrack.businessrules.br10_entry_deadline;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EntryDeadlineRuleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @Test
    void withinDeadlinePasses() {
        assertThatCode(() -> EntryDeadlineRule.check(TODAY.minusDays(3), TODAY, 3)).doesNotThrowAnyException();
    }

    @Test
    void lateOrFutureFails() {
        assertThatThrownBy(() -> EntryDeadlineRule.check(TODAY.minusDays(4), TODAY, 3)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> EntryDeadlineRule.check(TODAY.plusDays(1), TODAY, 3)).isInstanceOf(BusinessRuleViolation.class);
    }
}
