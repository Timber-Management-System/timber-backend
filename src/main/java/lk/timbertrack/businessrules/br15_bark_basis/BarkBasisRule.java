package lk.timbertrack.businessrules.br15_bark_basis;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;

/** BR-15 bark basis: volumes compared or added together must use the same basis (UNDER_BARK or OVER_BARK). */
public final class BarkBasisRule {

    public static final String UNDER_BARK = "UNDER_BARK";
    public static final String OVER_BARK = "OVER_BARK";

    private BarkBasisRule() {
    }

    public static void check(String expectedBasis, String actualBasis) {
        if (actualBasis == null || !actualBasis.equals(expectedBasis)) {
            throw new BusinessRuleViolation(BusinessRuleCode.BARK_BASIS_MISMATCH,
                    "expected " + expectedBasis + " but the measurement is " + actualBasis);
        }
    }
}
