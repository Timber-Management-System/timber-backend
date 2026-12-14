package lk.timbertrack.businessrules.br13_volume_method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator.Formula;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Same cases as the frontend BR-13 helper, so both sides compute the same m3. */
class VolumeCalculatorTest {

    private static final BigDecimal LENGTH = new BigDecimal("4.00");
    private static final BigDecimal SMALL = new BigDecimal("30");
    private static final BigDecimal MID = new BigDecimal("35");
    private static final BigDecimal LARGE = new BigDecimal("40");

    @Test
    void smalian() {
        assertThat(VolumeCalculator.volumeM3(Formula.SMALIAN, LENGTH, SMALL, null, LARGE, 3)).isEqualByComparingTo("0.393");
    }

    @Test
    void huber() {
        assertThat(VolumeCalculator.volumeM3(Formula.HUBER, LENGTH, null, MID, null, 3)).isEqualByComparingTo("0.385");
    }

    @Test
    void newton() {
        assertThat(VolumeCalculator.volumeM3(Formula.NEWTON, LENGTH, SMALL, MID, LARGE, 3)).isEqualByComparingTo("0.387");
    }

    @Test
    void approvedSettingsAreLocked() {
        assertThatThrownBy(() -> VolumeCalculator.checkEditable("APPROVED")).isInstanceOf(BusinessRuleViolation.class);
    }
}
