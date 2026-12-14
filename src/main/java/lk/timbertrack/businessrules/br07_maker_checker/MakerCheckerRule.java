package lk.timbertrack.businessrules.br07_maker_checker;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;

/**
 * BR-07 approvals (maker-checker): the person who created a record cannot approve it.
 * CrudService.transition(...) calls this for every approve action; the database CHECK is the backstop.
 */
public final class MakerCheckerRule {

    private MakerCheckerRule() {
    }

    public static void check(Long makerId, Long checkerId) {
        if (makerId != null && makerId.equals(checkerId)) {
            throw new BusinessRuleViolation(BusinessRuleCode.SELF_APPROVAL_NOT_ALLOWED, "you cannot approve a record you created");
        }
    }
}
