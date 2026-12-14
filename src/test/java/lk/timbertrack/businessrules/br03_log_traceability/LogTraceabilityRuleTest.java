package lk.timbertrack.businessrules.br03_log_traceability;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import org.junit.jupiter.api.Test;

class LogTraceabilityRuleTest {

    @Test
    void needsTreeAndPermit() {
        assertThatCode(() -> LogTraceabilityRule.check(1L, 2L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> LogTraceabilityRule.check(null, 2L)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> LogTraceabilityRule.check(1L, null)).isInstanceOf(BusinessRuleViolation.class);
    }
}
