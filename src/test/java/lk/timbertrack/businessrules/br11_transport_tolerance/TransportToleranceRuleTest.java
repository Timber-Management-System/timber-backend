package lk.timbertrack.businessrules.br11_transport_tolerance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TransportToleranceRuleTest {

    @Test
    void withinTwoPercentIsMatched() {
        TransportToleranceRule.Result r = TransportToleranceRule.evaluate(new BigDecimal("10.000"), new BigDecimal("9.800"), null);
        assertThat(r.status()).isEqualTo("MATCHED");
        assertThat(r.differencePct()).isEqualByComparingTo("2.00");
        assertThat(r.differenceM3()).isEqualByComparingTo("-0.200");
    }

    @Test
    void overTwoPercentIsFlagged() {
        assertThat(TransportToleranceRule.evaluate(new BigDecimal("10.000"), new BigDecimal("9.790"), null).status()).isEqualTo("FLAGGED");
    }
}
