package lk.timbertrack.businessrules.br01_permit_quota;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PermitQuotaRuleTest {

    @Test
    void allowsUpToTheQuota() {
        assertThatCode(() -> PermitQuotaRule.check(10, 9, new BigDecimal("50.000"), new BigDecimal("45.000"), 1, new BigDecimal("5.000")))
                .doesNotThrowAnyException();
    }

    @Test
    void blocksTooManyTrees() {
        assertThatThrownBy(() -> PermitQuotaRule.check(10, 10, null, null, 1, BigDecimal.ONE))
                .isInstanceOf(BusinessRuleViolation.class).hasMessageContaining("BR-01");
    }

    @Test
    void blocksTooMuchVolume() {
        assertThatThrownBy(() -> PermitQuotaRule.check(null, 0, new BigDecimal("50.000"), new BigDecimal("49.000"), 1, new BigDecimal("1.001")))
                .isInstanceOf(BusinessRuleViolation.class);
    }
}
