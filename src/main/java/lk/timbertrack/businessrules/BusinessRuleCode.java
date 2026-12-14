package lk.timbertrack.businessrules;

import lk.timbertrack.core.error.ErrorCode;

/** Error codes for BR-01 to BR-15 (SDD section 11). BR-11 has no code: it flags the trip instead. */
public enum BusinessRuleCode implements ErrorCode {
    PERMIT_QUOTA_EXCEEDED("BR-01", 422),
    PROTECTED_SPECIES_BLOCKED("BR-02", 422),
    TRACE_LINK_REQUIRED("BR-03", 422),
    TRANSPORT_PERMIT_INVALID("BR-04", 422),
    STOCK_INSUFFICIENT("BR-05", 422),
    PERMIT_NOT_VALID("BR-06", 422),
    SELF_APPROVAL_NOT_ALLOWED("BR-07", 403),
    CREDIT_HOLD("BR-08", 422),
    DELETE_NOT_ALLOWED("BR-09", 405),
    ENTRY_DEADLINE_PASSED("BR-10", 422),
    EXPORT_DOCS_INCOMPLETE("BR-12", 422),
    VOLUME_SETTINGS_LOCKED("BR-13", 409),
    YIELD_WASTAGE_MISMATCH("BR-14", 422),
    BARK_BASIS_MISMATCH("BR-15", 422);

    private final String rule;
    private final int httpStatus;

    BusinessRuleCode(String rule, int httpStatus) {
        this.rule = rule;
        this.httpStatus = httpStatus;
    }

    public String rule() {
        return rule;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
