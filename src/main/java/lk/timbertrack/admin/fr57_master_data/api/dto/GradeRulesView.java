package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.time.Instant;
import java.util.List;

/** The limits in force and, when one is waiting, the proposed change. */
public record GradeRulesView(RuleSet current, RuleSet pending) {

    /** {@code mine} = the caller submitted it, so they cannot approve it (BR-07). */
    public record RuleSet(long id, List<GradeRule> rules, String submittedBy, Instant submittedAt, String approvedBy,
            Instant approvedAt, boolean mine) {
    }
}
