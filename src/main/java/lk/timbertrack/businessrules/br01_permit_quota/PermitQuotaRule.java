package lk.timbertrack.businessrules.br01_permit_quota;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;

/**
 * BR-01 permit quota: felling can never take a permit's species quota (trees or m3) over its limit.
 * A null quota means "no limit in that unit". The database CHECK on licence.permit_species_quotas is the backstop.
 */
public final class PermitQuotaRule {

    private PermitQuotaRule() {
    }

    public static void check(Integer quotaTrees, int usedTrees, BigDecimal quotaM3, BigDecimal usedM3, int addTrees, BigDecimal addM3) {
        if (quotaTrees != null && usedTrees + addTrees > quotaTrees) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_QUOTA_EXCEEDED,
                    "tree quota exceeded (" + (usedTrees + addTrees) + " of " + quotaTrees + ")");
        }
        BigDecimal used = usedM3 == null ? BigDecimal.ZERO : usedM3;
        BigDecimal add = addM3 == null ? BigDecimal.ZERO : addM3;
        if (quotaM3 != null && used.add(add).compareTo(quotaM3) > 0) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_QUOTA_EXCEEDED,
                    "volume quota exceeded (" + used.add(add).toPlainString() + " m3 of " + quotaM3.toPlainString() + " m3)");
        }
    }
}
