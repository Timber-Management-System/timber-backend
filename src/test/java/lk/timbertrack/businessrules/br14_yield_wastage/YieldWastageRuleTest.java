package lk.timbertrack.businessrules.br14_yield_wastage;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class YieldWastageRuleTest {

    @Test
    void balancedWithinTolerance() {
        assertThatCode(() -> YieldWastageRule.check(new BigDecimal("10"), new BigDecimal("6.5"), new BigDecimal("3.4"), null)).doesNotThrowAnyException();
    }

    @Test
    void unbalancedFails() {
        assertThatThrownBy(() -> YieldWastageRule.check(new BigDecimal("10"), new BigDecimal("6"), new BigDecimal("3"), null))
                .isInstanceOf(BusinessRuleViolation.class);
    }
}
