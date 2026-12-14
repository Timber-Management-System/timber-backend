package lk.timbertrack.businessrules.br06_expired_licence_block;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.time.LocalDate;

/** BR-06 expired licence block: nothing can be done under a licence or permit that is not ACTIVE or has expired. */
public final class ExpiredLicenceBlockRule {

    private ExpiredLicenceBlockRule() {
    }

    public static void check(String what, String status, LocalDate expiresOn, LocalDate today) {
        if (!"ACTIVE".equals(status)) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_NOT_VALID, what + " is " + status + ", not ACTIVE");
        }
        if (expiresOn != null && expiresOn.isBefore(today)) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_NOT_VALID, what + " expired on " + expiresOn);
        }
    }
}
