package lk.timbertrack.businessrules.br04_transport_permit;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import java.time.LocalDate;

/** BR-04 transport permit: a trip needs an ACTIVE permit, valid on the day, and within its m3 and log limits. */
public final class TransportPermitRule {

    private TransportPermitRule() {
    }

    public static void check(String status, LocalDate validFrom, LocalDate validTo, LocalDate day, BigDecimal maxM3,
            BigDecimal loadedM3, Integer maxLogs, int logCount) {
        if (!"ACTIVE".equals(status)) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID, "the transport permit is not ACTIVE");
        }
        if ((validFrom != null && day.isBefore(validFrom)) || (validTo != null && day.isAfter(validTo))) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID, "the transport permit is not valid on " + day);
        }
        if (maxM3 != null && loadedM3 != null && loadedM3.compareTo(maxM3) > 0) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID,
                    "load " + loadedM3.toPlainString() + " m3 is over the permit limit of " + maxM3.toPlainString() + " m3");
        }
        if (maxLogs != null && logCount > maxLogs) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID,
                    logCount + " logs is over the permit limit of " + maxLogs);
        }
    }
}
