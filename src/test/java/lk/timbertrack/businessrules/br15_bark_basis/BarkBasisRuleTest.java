package lk.timbertrack.businessrules.br15_bark_basis;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import org.junit.jupiter.api.Test;

class BarkBasisRuleTest {

    @Test
    void sameBasisPasses() {
        assertThatCode(() -> BarkBasisRule.check(BarkBasisRule.UNDER_BARK, BarkBasisRule.UNDER_BARK)).doesNotThrowAnyException();
        assertThatThrownBy(() -> BarkBasisRule.check(BarkBasisRule.UNDER_BARK, BarkBasisRule.OVER_BARK)).isInstanceOf(BusinessRuleViolation.class);
    }
}
