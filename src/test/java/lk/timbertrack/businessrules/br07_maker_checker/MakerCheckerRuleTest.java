package lk.timbertrack.businessrules.br07_maker_checker;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import org.junit.jupiter.api.Test;

class MakerCheckerRuleTest {

    @Test
    void makerCannotApprove() {
        assertThatThrownBy(() -> MakerCheckerRule.check(7L, 7L)).isInstanceOf(BusinessRuleViolation.class).hasMessageContaining("BR-07");
        assertThatCode(() -> MakerCheckerRule.check(7L, 8L)).doesNotThrowAnyException();
        assertThatCode(() -> MakerCheckerRule.check(null, 8L)).doesNotThrowAnyException();
    }
}
