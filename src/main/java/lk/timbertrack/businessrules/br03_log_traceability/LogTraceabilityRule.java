package lk.timbertrack.businessrules.br03_log_traceability;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;

/** BR-03 log traceability: every log must link back to a felled tree and its felling permit. */
public final class LogTraceabilityRule {

    private LogTraceabilityRule() {
    }

    public static void check(Long felledTreeId, Long permitId) {
        if (felledTreeId == null) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRACE_LINK_REQUIRED, "the log has no felled tree");
        }
        if (permitId == null) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRACE_LINK_REQUIRED, "the felled tree has no felling permit");
        }
    }
}
