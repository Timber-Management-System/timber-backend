package lk.timbertrack.finance.fr47_wages.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Everything the wages screen shows (the frontend's WageData): workers, wage records of the last year, and the m³ each
 * crew produced or handled per week (Monday date -> crew -> m³) for labour cost per m³.
 */
public record WageData(List<WorkerView> workers, List<Record> records, Map<String, Map<String, BigDecimal>> output) {

    /** id is the worker code. crew: FELLING, TRANSPORT, SAWMILL or YARD. */
    public record WorkerView(String id, String name, String crew, String site, BigDecimal dailyRate, BigDecimal otRate) {
    }

    /** One worker's week. status: SUBMITTED or APPROVED. */
    public record Record(String id, String workerId, LocalDate weekStart, BigDecimal daysWorked, BigDecimal dailyRate, BigDecimal otHours,
            BigDecimal otRate, BigDecimal allowances, BigDecimal deductions, String status, String enteredBy, Instant enteredAt,
            String approvedBy, List<Adjustment> adjustments) {
    }

    /** A correction (BR-09): who, when, why, and each value before and after. */
    public record Adjustment(Instant at, String by, String reason, List<Change> changes) {
    }

    public record Change(String field, BigDecimal from, BigDecimal to) {
    }
}
