package lk.timbertrack.businessrules.br05_no_negative_stock;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;

/** BR-05 no negative stock: you can only take what is on hand and not reserved by someone else. */
public final class StockAvailabilityRule {

    private StockAvailabilityRule() {
    }

    public static BigDecimal available(BigDecimal onHand, BigDecimal reserved) {
        BigDecimal on = onHand == null ? BigDecimal.ZERO : onHand;
        BigDecimal res = reserved == null ? BigDecimal.ZERO : reserved;
        return on.subtract(res);
    }

    public static void check(BigDecimal onHand, BigDecimal reserved, BigDecimal requested) {
        if (requested == null || requested.signum() <= 0) {
            throw new IllegalArgumentException("requested must be more than 0");
        }
        BigDecimal free = available(onHand, reserved);
        if (requested.compareTo(free) > 0) {
            throw new BusinessRuleViolation(BusinessRuleCode.STOCK_INSUFFICIENT,
                    "only " + free.toPlainString() + " m3 is available, " + requested.toPlainString() + " m3 requested");
        }
    }
}
