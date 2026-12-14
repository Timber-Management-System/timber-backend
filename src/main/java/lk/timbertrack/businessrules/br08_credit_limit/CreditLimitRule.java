package lk.timbertrack.businessrules.br08_credit_limit;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;

/** BR-08 credit limit: no new order or dispatch for a customer on hold or over their limit (unless an override is approved). */
public final class CreditLimitRule {

    private CreditLimitRule() {
    }

    public static void check(boolean onHold, BigDecimal creditLimit, BigDecimal outstanding, BigDecimal newAmount, boolean overrideApproved) {
        if (overrideApproved) {
            return;
        }
        if (onHold) {
            throw new BusinessRuleViolation(BusinessRuleCode.CREDIT_HOLD, "the customer is on credit hold");
        }
        if (creditLimit != null) {
            BigDecimal total = (outstanding == null ? BigDecimal.ZERO : outstanding).add(newAmount == null ? BigDecimal.ZERO : newAmount);
            if (total.compareTo(creditLimit) > 0) {
                throw new BusinessRuleViolation(BusinessRuleCode.CREDIT_HOLD,
                        "this takes the customer to " + total.toPlainString() + " LKR, over the limit of " + creditLimit.toPlainString() + " LKR");
            }
        }
    }
}
