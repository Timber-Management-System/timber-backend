package lk.timbertrack.finance.fr47_wages.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br10_entry_deadline.EntryDeadlineRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentInput;
import lk.timbertrack.finance.fr47_wages.api.dto.WageData;
import lk.timbertrack.finance.fr47_wages.api.dto.WageData.Adjustment;
import lk.timbertrack.finance.fr47_wages.api.dto.WageData.Change;
import lk.timbertrack.finance.fr47_wages.api.dto.WageData.WorkerView;
import lk.timbertrack.finance.fr47_wages.api.dto.WageInput;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-47 wage inputs (S-18.20). The sums match the frontend's utils/wages:
 *
 * <pre>
 *   gross = days worked x daily rate + overtime hours x overtime rate + allowances   (rounded to cents)
 *   net   = gross - deductions, never below 0
 * </pre>
 *
 * A record is for one worker and one week (stored as the Monday), entered no later than 7 days after the week ends
 * (BR-10) and approved by someone other than the person who entered or last corrected it (BR-07). Approved records are
 * never edited or deleted: a correction is an adjustment with a reason, which needs approval again (BR-09).
 */
@Service
public class WageService {

    /** BR-10: days after the week ends that wages may still be entered (the frontend's WAGE_ENTRY_DAYS). */
    public static final int ENTRY_DAYS = 7;
    /** BR-09: shortest reason for a correction. */
    public static final int REASON_MIN = 10;
    /** How far back the screen goes. */
    public static final int HISTORY_WEEKS = 52;

    private static final BigDecimal MAX_DAYS = BigDecimal.valueOf(7);
    private static final BigDecimal MAX_OT = BigDecimal.valueOf(40);
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    /** The six values of a record, in the frontend's field names. */
    private record Amounts(BigDecimal daysWorked, BigDecimal dailyRate, BigDecimal otHours, BigDecimal otRate, BigDecimal allowances,
            BigDecimal deductions) {

        BigDecimal gross() {
            return daysWorked.multiply(dailyRate).add(otHours.multiply(otRate)).add(allowances).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal net() {
            return gross().subtract(deductions).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        }

        Map<String, BigDecimal> byField() {
            Map<String, BigDecimal> m = new LinkedHashMap<>();
            m.put("daysWorked", daysWorked);
            m.put("dailyRate", dailyRate);
            m.put("otHours", otHours);
            m.put("otRate", otRate);
            m.put("allowances", allowances);
            m.put("deductions", deductions);
            return m;
        }
    }

    private record Row(long id, String status, Long createdBy, Long submittedBy, Amounts amounts) {
    }

    private static final String RECORDS = """
            SELECT r.id, w.worker_code, r.week_start, r.days_worked, r.daily_rate, r.overtime_hours, r.overtime_rate, r.allowances,
                   r.deductions, r.status, eu.full_name AS entered_by, r.created_at, au.full_name AS approved_by
              FROM finance.wage_records r
              JOIN finance.workers w ON w.id = r.worker_id
              LEFT JOIN auth.users eu ON eu.id = r.created_by
              LEFT JOIN auth.users au ON au.id = r.approved_by
             WHERE r.week_start >= :from AND (CAST(:id AS bigint) IS NULL OR r.id = :id)
             ORDER BY r.week_start DESC, w.crew, w.full_name, r.id
            """;

    private static final String ADJUSTMENTS = """
            SELECT a.wage_record_id, a.created_at, u.full_name AS by_name, a.reason, a.changes::text AS changes
              FROM finance.wage_adjustments a
              JOIN finance.wage_records r ON r.id = a.wage_record_id
              LEFT JOIN auth.users u ON u.id = a.created_by
             WHERE r.week_start >= :from AND (CAST(:id AS bigint) IS NULL OR r.id = :id)
             ORDER BY a.wage_record_id, a.created_at, a.id
            """;

    /**
     * m³ per crew and week: trees felled (FR-16), timber loaded on trips that were not cancelled (FR-21), sawmill
     * output (FR-26) and stock moved in the yard (FR-31). Weeks start on Monday, in company time.
     */
    private static final String OUTPUT = """
            SELECT week, crew, sum(m3) AS m3 FROM (
                SELECT date_trunc('week', ft.felled_on)::date AS week, 'FELLING' AS crew, ft.total_volume_m3 AS m3
                  FROM felling.felled_trees ft
                 WHERE ft.felled_on >= :from AND ft.status IS DISTINCT FROM 'VOIDED'
                UNION ALL
                SELECT date_trunc('week', (COALESCE(t.departed_at, t.planned_departure) AT TIME ZONE 'Asia/Colombo'))::date, 'TRANSPORT',
                       t.loaded_m3
                  FROM transport.trips t
                 WHERE t.status <> 'CANCELLED' AND COALESCE(t.departed_at, t.planned_departure) >= :from
                UNION ALL
                SELECT date_trunc('week', po.produced_on)::date, 'SAWMILL', po.total_m3
                  FROM sawmill.production_outputs po
                 WHERE po.status <> 'DRAFT' AND po.produced_on >= :from
                UNION ALL
                SELECT date_trunc('week', (m.posted_at AT TIME ZONE 'Asia/Colombo'))::date, 'YARD', m.quantity_m3
                  FROM inventory.stock_movements m
                 WHERE m.status = 'POSTED' AND m.posted_at >= :from
            ) x
             WHERE m3 IS NOT NULL
             GROUP BY week, crew
             ORDER BY week, crew
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ObjectMapper json;

    public WageService(NamedParameterJdbcTemplate jdbc, AuditService audit, ObjectMapper json) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.json = json;
    }

    // ---- reading --------------------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public WageData data() {
        LocalDate from = monday(CompanyClock.today()).minusWeeks(HISTORY_WEEKS);
        List<WorkerView> workers = jdbc.query("""
                SELECT worker_code, COALESCE(full_name, worker_code) AS name, crew, site, COALESCE(daily_rate, 0) AS daily_rate,
                       COALESCE(overtime_rate, 0) AS overtime_rate
                  FROM finance.workers
                 WHERE status = 'ACTIVE' OR EXISTS (SELECT 1 FROM finance.wage_records r WHERE r.worker_id = workers.id AND r.week_start >= :from)
                 ORDER BY crew NULLS LAST, lower(COALESCE(full_name, worker_code))
                """, new MapSqlParameterSource("from", from), (rs, n) -> new WorkerView(rs.getString("worker_code"), rs.getString("name"),
                rs.getString("crew"), rs.getString("site"), rs.getBigDecimal("daily_rate"), rs.getBigDecimal("overtime_rate")));
        Map<String, Map<String, BigDecimal>> output = new TreeMap<>();
        jdbc.query(OUTPUT, new MapSqlParameterSource("from", from), rs -> {
            output.computeIfAbsent(rs.getDate("week").toLocalDate().toString(), k -> new LinkedHashMap<>())
                    .put(rs.getString("crew"), rs.getBigDecimal("m3"));
        });
        return new WageData(workers, records(from, null), output);
    }

    // ---- S-18.20 add a record -------------------------------------------------------------------------------------------

    @Transactional
    public WageData.Record add(WageInput in) {
        Amounts amounts = new Amounts(in.daysWorked(), in.dailyRate(), in.otHours(), in.otRate(), in.allowances(), in.deductions());
        validate(amounts);
        LocalDate week = monday(in.weekStart());
        checkDeadline(week);
        List<Map<String, Object>> workers = jdbc.queryForList("SELECT id, status FROM finance.workers WHERE upper(worker_code) = upper(:code)",
                new MapSqlParameterSource("code", in.workerId().trim()));
        if (workers.isEmpty()) {
            throw new NotFoundException("worker", in.workerId());
        }
        long worker = ((Number) workers.get(0).get("id")).longValue();
        if (!"ACTIVE".equals(workers.get(0).get("status"))) {
            throw new ApiException(WageErrorCode.WRONG_STATUS, "Worker " + in.workerId() + " is not active", Map.of("field", "workerId"));
        }
        Boolean exists = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM finance.wage_records WHERE worker_id = :worker AND week_start = :week)",
                new MapSqlParameterSource("worker", worker).addValue("week", week), Boolean.class);
        if (Boolean.TRUE.equals(exists)) {
            throw new ApiException(WageErrorCode.DUPLICATE, "Worker " + in.workerId() + " already has wages for the week of " + week,
                    Map.of("field", "weekStart"));
        }
        Long user = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO finance.wage_records (worker_id, week_start, days_worked, daily_rate, overtime_hours, overtime_rate, allowances,
                                                  gross, deductions, net, status, submitted_by, created_by, updated_by)
                VALUES (:worker, :week, :days, :rate, :ot, :otRate, :allowances, :gross, :deductions, :net, 'SUBMITTED', :user, :user, :user)
                RETURNING id
                """, values(amounts).addValue("worker", worker).addValue("week", week).addValue("user", user), Long.class);
        WageData.Record saved = record(id);
        audit.record("CREATE", "finance.wage_records", id, null, saved);
        return saved;
    }

    // ---- corrections (BR-09) --------------------------------------------------------------------------------------------

    /** Correct a record. Old and new values and the reason are kept; the record needs approval again. */
    @Transactional
    public WageData.Record adjust(long id, WageAdjustmentInput in) {
        String reason = in.reason() == null ? "" : in.reason().trim();
        if (reason.length() < REASON_MIN) {
            throw new ApiException(WageErrorCode.REASON_REQUIRED, "BR-09: give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason", "min", REASON_MIN));
        }
        Amounts next = new Amounts(in.daysWorked(), in.dailyRate(), in.otHours(), in.otRate(), in.allowances(), in.deductions());
        validate(next);
        Row row = lock(id);
        if ("PAID".equals(row.status())) {
            throw new ApiException(WageErrorCode.WRONG_STATUS, "Paid wages can't be corrected");
        }
        List<Change> changes = new ArrayList<>();
        Map<String, BigDecimal> before = row.amounts().byField();
        next.byField().forEach((field, to) -> {
            BigDecimal from = before.get(field);
            if (from == null || from.compareTo(to) != 0) {
                changes.add(new Change(field, from, to));
            }
        });
        WageData.Record old = record(id);
        if (changes.isEmpty()) {
            return old;
        }
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO finance.wage_adjustments (wage_record_id, amount, reason, status, changes, created_by, updated_by)
                VALUES (:record, :amount, :reason, 'RECORDED', CAST(:changes AS jsonb), :user, :user)
                """, new MapSqlParameterSource("record", id).addValue("amount", next.gross().subtract(row.amounts().gross()))
                .addValue("reason", reason).addValue("changes", write(changes)).addValue("user", user));
        jdbc.update("""
                UPDATE finance.wage_records
                   SET days_worked = :days, daily_rate = :rate, overtime_hours = :ot, overtime_rate = :otRate, allowances = :allowances,
                       gross = :gross, deductions = :deductions, net = :net, status = 'SUBMITTED', submitted_by = :user,
                       approved_by = NULL, approved_at = NULL, updated_at = now(), updated_by = :user, version = version + 1
                 WHERE id = :id
                """, values(next).addValue("id", id).addValue("user", user));
        WageData.Record saved = record(id);
        audit.record("ADJUST", "finance.wage_records", id, old, Map.of("record", saved, "reason", reason));
        return saved;
    }

    // ---- approval (BR-07) -----------------------------------------------------------------------------------------------

    /**
     * Approve submitted records, usually a whole week. Records the approver entered or last corrected are skipped (BR-07);
     * when only one record is sent that is an error. Returns how many were approved.
     */
    @Transactional
    public int approve(List<String> ids) {
        Long user = CurrentUser.idOrNull();
        int approved = 0;
        for (String text : ids) {
            Long id = parse(text);
            if (id == null) {
                continue;
            }
            Row row = jdbc.query("""
                    SELECT id, status, created_by, submitted_by, days_worked, daily_rate, overtime_hours, overtime_rate, allowances, deductions
                      FROM finance.wage_records WHERE id = :id FOR NO KEY UPDATE
                    """, new MapSqlParameterSource("id", id), this::row).stream().findFirst().orElse(null);
            if (row == null || !"SUBMITTED".equals(row.status())) {
                continue;
            }
            if (user != null && (Objects.equals(user, row.createdBy()) || Objects.equals(user, row.submittedBy()))) {
                if (ids.size() == 1) {
                    throw new ApiException(WageErrorCode.SELF_APPROVAL, "BR-07: someone else must approve wages you entered or corrected");
                }
                continue;
            }
            jdbc.update("""
                    UPDATE finance.wage_records
                       SET status = 'APPROVED', approved_by = :user, approved_at = now(), updated_at = now(), updated_by = :user,
                           version = version + 1
                     WHERE id = :id
                    """, new MapSqlParameterSource("id", id).addValue("user", user));
            audit.record("APPROVE", "finance.wage_records", id, Map.of("status", "SUBMITTED"), Map.of("status", "APPROVED"));
            approved++;
        }
        return approved;
    }

    // ---- rules ----------------------------------------------------------------------------------------------------------

    /** The frontend's wageProblems: no negatives, at most 7 days and 40 overtime hours, deductions within the gross. */
    private static void validate(Amounts a) {
        List<BigDecimal> all = List.of(a.daysWorked(), a.dailyRate(), a.otHours(), a.otRate(), a.allowances(), a.deductions());
        String problem = null;
        if (all.stream().anyMatch(v -> v.signum() < 0)) {
            problem = "NEGATIVE";
        } else if (a.daysWorked().compareTo(MAX_DAYS) > 0) {
            problem = "TOO_MANY_DAYS";
        } else if (a.otHours().compareTo(MAX_OT) > 0) {
            problem = "TOO_MUCH_OT";
        } else if (a.daysWorked().stripTrailingZeros().scale() > 1 || a.otHours().stripTrailingZeros().scale() > 2
                || List.of(a.dailyRate(), a.otRate(), a.allowances(), a.deductions()).stream()
                        .anyMatch(v -> v.stripTrailingZeros().scale() > 2 || v.compareTo(MAX_AMOUNT) > 0)) {
            problem = "PRECISION";
        } else if (a.deductions().compareTo(a.gross()) > 0) {
            problem = "DEDUCTIONS_TOO_HIGH";
        }
        if (problem != null) {
            throw new ApiException(WageErrorCode.INVALID_NUMBERS, "Check the numbers (" + problem + ")", Map.of("problem", problem));
        }
    }

    /** BR-10 for a week: a week still running is fine; once it ends there are 7 days to enter it. */
    private static void checkDeadline(LocalDate week) {
        LocalDate today = CompanyClock.today();
        if (week.isAfter(today)) {
            throw new ApiException(WageErrorCode.FUTURE_DATE, "The week of " + week + " has not started yet", Map.of("field", "weekStart"));
        }
        LocalDate end = week.plusDays(6);
        try {
            EntryDeadlineRule.check(end.isAfter(today) ? today : end, today, ENTRY_DAYS);
        } catch (BusinessRuleViolation late) {
            throw new ApiException(WageErrorCode.ENTRY_TOO_LATE, "BR-10: wages are entered within " + ENTRY_DAYS
                    + " days after the week ends", Map.of("field", "weekStart", "maxDays", ENTRY_DAYS));
        }
    }

    static LocalDate monday(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // ---- helpers --------------------------------------------------------------------------------------------------------

    private WageData.Record record(long id) {
        List<WageData.Record> found = records(LocalDate.of(1900, 1, 1), id);
        if (found.isEmpty()) {
            throw new NotFoundException("wage record", id);
        }
        return found.get(0);
    }

    private List<WageData.Record> records(LocalDate from, Long id) {
        MapSqlParameterSource p = new MapSqlParameterSource("from", from).addValue("id", id);
        Map<Long, List<Adjustment>> adjustments = new LinkedHashMap<>();
        jdbc.query(ADJUSTMENTS, p, rs -> {
            adjustments.computeIfAbsent(rs.getLong("wage_record_id"), k -> new ArrayList<>()).add(new Adjustment(
                    rs.getTimestamp("created_at").toInstant(), rs.getString("by_name"), rs.getString("reason"), read(rs.getString("changes"))));
        });
        return jdbc.query(RECORDS, p, (rs, n) -> {
            long recordId = rs.getLong("id");
            return new WageData.Record(String.valueOf(recordId), rs.getString("worker_code"), rs.getDate("week_start").toLocalDate(),
                    rs.getBigDecimal("days_worked"), rs.getBigDecimal("daily_rate"), rs.getBigDecimal("overtime_hours"),
                    rs.getBigDecimal("overtime_rate"), rs.getBigDecimal("allowances"), rs.getBigDecimal("deductions"),
                    rs.getString("status"), rs.getString("entered_by"), rs.getTimestamp("created_at").toInstant(),
                    rs.getString("approved_by"), adjustments.getOrDefault(recordId, List.of()));
        });
    }

    private Row lock(long id) {
        return jdbc.query("""
                SELECT id, status, created_by, submitted_by, days_worked, daily_rate, overtime_hours, overtime_rate, allowances, deductions
                  FROM finance.wage_records WHERE id = :id FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", id), this::row).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("wage record", id));
    }

    private Row row(ResultSet rs, int n) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("status"), (Long) rs.getObject("created_by", Long.class),
                (Long) rs.getObject("submitted_by", Long.class), new Amounts(zero(rs.getBigDecimal("days_worked")),
                zero(rs.getBigDecimal("daily_rate")), zero(rs.getBigDecimal("overtime_hours")), zero(rs.getBigDecimal("overtime_rate")),
                zero(rs.getBigDecimal("allowances")), zero(rs.getBigDecimal("deductions"))));
    }

    private static MapSqlParameterSource values(Amounts a) {
        return new MapSqlParameterSource("days", a.daysWorked()).addValue("rate", a.dailyRate()).addValue("ot", a.otHours())
                .addValue("otRate", a.otRate()).addValue("allowances", a.allowances()).addValue("deductions", a.deductions())
                .addValue("gross", a.gross()).addValue("net", a.net());
    }

    private String write(List<Change> changes) {
        try {
            return json.writeValueAsString(changes);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Change> read(String text) {
        try {
            return text == null ? List.of() : json.readValue(text, new TypeReference<List<Change>>() { });
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static Long parse(String id) {
        try {
            return id == null ? null : Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
