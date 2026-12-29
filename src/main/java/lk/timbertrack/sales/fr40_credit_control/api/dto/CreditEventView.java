package lk.timbertrack.sales.fr40_credit_control.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One change to a customer's credit (BR-09: kept for the audit trail). type: HOLD, RELEASE, LIMIT or REMINDER.
 * from / to are the credit limits before and after (LIMIT only).
 */
public record CreditEventView(String id, String customerCode, String type, Instant at, String by, String note, BigDecimal from,
        BigDecimal to) {
}
