package lk.timbertrack.businessrules.br08_credit_limit;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CreditLimitRuleTest {

    @Test
    void withinLimitPasses() {
        assertThatCode(() -> CreditLimitRule.check(false, new BigDecimal("100000"), new BigDecimal("60000"), new BigDecimal("40000"), false))
                .doesNotThrowAnyException();
    }

    @Test
    void holdOrOverLimitFailsUnlessOverridden() {
        assertThatThrownBy(() -> CreditLimitRule.check(true, null, null, BigDecimal.ONE, false)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> CreditLimitRule.check(false, new BigDecimal("100000"), new BigDecimal("60000"), new BigDecimal("40001"), false))
                .isInstanceOf(BusinessRuleViolation.class);
        assertThatCode(() -> CreditLimitRule.check(true, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.TEN, true)).doesNotThrowAnyException();
    }
}
