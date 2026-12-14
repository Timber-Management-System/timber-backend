package lk.timbertrack.businessrules.br14_yield_wastage;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;

/** BR-14 yield and wastage: input m3 must equal output m3 + wastage m3, within a tolerance % of the input. */
public final class YieldWastageRule {

    public static final BigDecimal DEFAULT_TOLERANCE_PCT = new BigDecimal("2.0");

    private YieldWastageRule() {
    }

    public static void check(BigDecimal inputM3, BigDecimal outputM3, BigDecimal wastageM3, BigDecimal tolerancePct) {
        BigDecimal tolerance = tolerancePct == null ? DEFAULT_TOLERANCE_PCT : tolerancePct;
        BigDecimal accounted = outputM3.add(wastageM3);
        BigDecimal gap = inputM3.subtract(accounted).abs();
        BigDecimal allowed = inputM3.multiply(tolerance).divide(new BigDecimal("100"));
        if (gap.compareTo(allowed) > 0) {
            throw new BusinessRuleViolation(BusinessRuleCode.YIELD_WASTAGE_MISMATCH,
                    "input " + inputM3.toPlainString() + " m3 but output + wastage is " + accounted.toPlainString() + " m3");
        }
    }
}
