package lk.timbertrack.businessrules.br05_no_negative_stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class StockAvailabilityRuleTest {

    @Test
    void reservedStockIsNotAvailable() {
        assertThat(StockAvailabilityRule.available(new BigDecimal("10"), new BigDecimal("4"))).isEqualByComparingTo("6");
        assertThatCode(() -> StockAvailabilityRule.check(new BigDecimal("10"), new BigDecimal("4"), new BigDecimal("6"))).doesNotThrowAnyException();
        assertThatThrownBy(() -> StockAvailabilityRule.check(new BigDecimal("10"), new BigDecimal("4"), new BigDecimal("6.001")))
                .isInstanceOf(BusinessRuleViolation.class).hasMessageContaining("BR-05");
    }
}
