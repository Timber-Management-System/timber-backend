package lk.timbertrack.businessrules.br06_expired_licence_block;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ExpiredLicenceBlockRuleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @Test
    void activeAndNotExpiredPasses() {
        assertThatCode(() -> ExpiredLicenceBlockRule.check("Permit FP-1", "ACTIVE", TODAY, TODAY)).doesNotThrowAnyException();
    }

    @Test
    void expiredOrSuspendedFails() {
        assertThatThrownBy(() -> ExpiredLicenceBlockRule.check("Permit FP-1", "ACTIVE", TODAY.minusDays(1), TODAY)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> ExpiredLicenceBlockRule.check("Permit FP-1", "SUSPENDED", null, TODAY)).isInstanceOf(BusinessRuleViolation.class);
    }
}
