package lk.timbertrack.businessrules;

import lk.timbertrack.core.error.ApiException;

/** Thrown by a business rule. The message starts with the rule number, for example "BR-05: ...". */
public class BusinessRuleViolation extends ApiException {

    public BusinessRuleViolation(BusinessRuleCode code, String message) {
        super(code, code.rule() + ": " + message);
    }
}
