package lk.timbertrack.businessrules.br02_protected_species;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import org.junit.jupiter.api.Test;

class ProtectedSpeciesRuleTest {

    @Test
    void normalSpeciesNeedsNothing() {
        assertThatCode(() -> ProtectedSpeciesRule.check(false, null)).doesNotThrowAnyException();
    }

    @Test
    void protectedSpeciesNeedsApproval() {
        assertThatThrownBy(() -> ProtectedSpeciesRule.check(true, " ")).isInstanceOf(BusinessRuleViolation.class);
        assertThatCode(() -> ProtectedSpeciesRule.check(true, "FD/2026/14")).doesNotThrowAnyException();
    }
}
