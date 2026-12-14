package lk.timbertrack.businessrules.br04_transport_permit;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TransportPermitRuleTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 31);

    @Test
    void validPermitPasses() {
        assertThatCode(() -> TransportPermitRule.check("ACTIVE", FROM, TO, LocalDate.of(2026, 12, 14), new BigDecimal("20"), new BigDecimal("19.5"), 30, 30))
                .doesNotThrowAnyException();
    }

    @Test
    void wrongStatusDateOrLoadFails() {
        LocalDate day = LocalDate.of(2026, 12, 14);
        assertThatThrownBy(() -> TransportPermitRule.check("DRAFT", FROM, TO, day, null, null, null, 0)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> TransportPermitRule.check("ACTIVE", FROM, TO, LocalDate.of(2027, 1, 1), null, null, null, 0)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> TransportPermitRule.check("ACTIVE", FROM, TO, day, new BigDecimal("20"), new BigDecimal("20.001"), null, 0)).isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> TransportPermitRule.check("ACTIVE", FROM, TO, day, null, null, 30, 31)).isInstanceOf(BusinessRuleViolation.class);
    }
}
