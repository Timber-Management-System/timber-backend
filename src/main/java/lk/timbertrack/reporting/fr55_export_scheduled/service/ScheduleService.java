package lk.timbertrack.reporting.fr55_export_scheduled.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ScheduleInput;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ScheduleView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * S-20.2 report schedules: create, change, pause and resume. Schedules are never deleted, so their run history stays
 * (BR-09). Each change is audited and moves next_run_at (Asia/Colombo).
 */
@Service
public class ScheduleService {

    public static final String TABLE = "reporting.report_schedules";
    /** The frontend's report catalog (utils/catalog.ts). */
    public static final List<String> REPORTS = List.of("permit-utilization", "expiry", "felling-production", "inventory-ageing",
            "sales-receivables", "profitability", "traceability-audit");
    public static final List<String> FORMATS = List.of("PDF", "XLSX", "CSV");
    public static final List<String> FREQUENCIES = List.of("DAILY", "WEEKLY", "MONTHLY");
    public static final List<String> COVERAGES = List.of("PREVIOUS_DAY", "PREVIOUS_WEEK", "PREVIOUS_MONTH", "SNAPSHOT");
    private static final Pattern TIME = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm").withZone(CompanyClock.ZONE);

    /** A schedule as stored. */
    public record Row(long id, String name, String reportId, String format, String frequency, int day, LocalTime time, String coverage,
            List<String> recipients, boolean active, String owner, Instant updatedAt, Instant nextRunAt) {
    }

    private static final String SELECT = """
            SELECT s.id, s.name, s.report_code, s.format, s.frequency, s.day_of_week, s.day_of_month, s.run_time, s.coverage,
                   s.recipients::text AS recipients, s.active, s.updated_at, s.next_run_at, COALESCE(u.full_name, 'System') AS owner
              FROM reporting.report_schedules s
              LEFT JOIN auth.users u ON u.id = s.owner_id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ObjectMapper json;

    public ScheduleService(NamedParameterJdbcTemplate jdbc, AuditService audit, ObjectMapper json) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<ScheduleView> list() {
        return jdbc.query(SELECT + " ORDER BY s.updated_at DESC, s.id DESC", Map.of(), (rs, i) -> view(row(rs)));
    }

    @Transactional(readOnly = true)
    public Row load(long id) {
        List<Row> rows = jdbc.query(SELECT + " WHERE s.id = :id", Map.of("id", id), (rs, i) -> row(rs));
        if (rows.isEmpty()) {
            throw new NotFoundException("report schedule", id);
        }
        return rows.get(0);
    }

    @Transactional
    public ScheduleView create(ScheduleInput in) {
        Valid v = validate(in);
        Long id = jdbc.queryForObject("""
                INSERT INTO reporting.report_schedules (name, report_code, format, frequency, day_of_week, day_of_month, run_time, coverage,
                                                        recipients, owner_id, active, next_run_at, created_by, updated_by)
                VALUES (:name, :report, :format, :frequency, :dow, :dom, :time, :coverage, CAST(:recipients AS jsonb), :by, :active, :next, :by, :by)
                RETURNING id
                """, params(v).addValue("by", CurrentUser.requireId()), Long.class);
        ScheduleView created = view(load(id));
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    @Transactional
    public ScheduleView update(long id, ScheduleInput in) {
        ScheduleView before = view(load(id));
        Valid v = validate(in);
        jdbc.update("""
                UPDATE reporting.report_schedules
                   SET name = :name, report_code = :report, format = :format, frequency = :frequency, day_of_week = :dow, day_of_month = :dom,
                       run_time = :time, coverage = :coverage, recipients = CAST(:recipients AS jsonb), active = :active, next_run_at = :next,
                       updated_by = :by, updated_at = now(), version = version + 1
                 WHERE id = :id
                """, params(v).addValue("by", CurrentUser.requireId()).addValue("id", id));
        ScheduleView after = view(load(id));
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    /** Pause (active = false) or resume. Resuming sets the next run from now. */
    @Transactional
    public ScheduleView setActive(long id, boolean active) {
        Row row = load(id);
        if (row.active() != active) {
            Instant next = active ? ScheduleTiming.nextFromNow(row.frequency(), row.day(), row.time()) : null;
            jdbc.update("""
                    UPDATE reporting.report_schedules SET active = :active, next_run_at = :next, updated_by = :by, updated_at = now(),
                           version = version + 1 WHERE id = :id
                    """, new MapSqlParameterSource("active", active).addValue("next", next == null ? null : java.sql.Timestamp.from(next))
                    .addValue("by", CurrentUser.requireId()).addValue("id", id));
            audit.record(active ? "RESUME" : "PAUSE", TABLE, id, Map.of("active", row.active()), Map.of("active", active));
        }
        return view(load(id));
    }

    /** After a scheduled run: the next run strictly after now. */
    @Transactional
    public void moveForward(long id) {
        Row row = load(id);
        Instant next = ScheduleTiming.next(row.frequency(), row.day(), row.time(), java.time.ZonedDateTime.now(CompanyClock.ZONE));
        jdbc.update("UPDATE reporting.report_schedules SET next_run_at = :next, updated_at = updated_at WHERE id = :id",
                new MapSqlParameterSource("next", java.sql.Timestamp.from(next)).addValue("id", id));
    }

    private record Valid(String name, String reportId, String format, String frequency, int day, LocalTime time, String coverage,
            List<String> recipients, boolean active, Instant next) {
    }

    /** The frontend's scheduleProblems(), in the same order; the first problem is the answer. */
    private Valid validate(ScheduleInput in) {
        String name = in.name() == null ? "" : in.name().trim();
        if (name.isEmpty() || name.length() > 120) {
            throw new ApiException(ExportErrorCode.NAME_REQUIRED, "Give the schedule a name (at most 120 characters)");
        }
        String time = in.time() == null ? "" : in.time().trim();
        if (!TIME.matcher(time).matches()) {
            throw new ApiException(ExportErrorCode.INVALID_TIME, "Enter a time such as 07:00");
        }
        String frequency = upper(in.frequency());
        if (!FREQUENCIES.contains(frequency)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "frequency is DAILY, WEEKLY or MONTHLY");
        }
        int day = in.day() == null ? 0 : in.day();
        if ("WEEKLY".equals(frequency) && (day < 1 || day > 7) || "MONTHLY".equals(frequency) && (day < 1 || day > 28)) {
            throw new ApiException(ExportErrorCode.INVALID_DAY, "WEEKLY: 1 (Monday) to 7 (Sunday); MONTHLY: 1 to 28");
        }
        if ("DAILY".equals(frequency)) {
            day = 0;
        }
        ScheduleTiming.Recipients r = ScheduleTiming.recipients(in.recipients());
        if (!r.invalid().isEmpty()) {
            throw new ApiException(ExportErrorCode.INVALID_EMAIL, "Not an e-mail address: " + String.join(", ", r.invalid()),
                    Map.of("invalid", r.invalid()));
        }
        if (r.valid().isEmpty()) {
            throw new ApiException(ExportErrorCode.RECIPIENT_REQUIRED, "Add at least one e-mail address");
        }
        if (r.valid().size() > ScheduleTiming.MAX_RECIPIENTS) {
            throw new ApiException(ExportErrorCode.TOO_MANY_RECIPIENTS, "Send to " + ScheduleTiming.MAX_RECIPIENTS + " addresses or fewer",
                    Map.of("max", ScheduleTiming.MAX_RECIPIENTS));
        }
        String report = in.reportId() == null ? "" : in.reportId().trim();
        if (!REPORTS.contains(report)) {
            throw new ApiException(ExportErrorCode.INVALID_REPORT, "Not a report in the catalog: " + report);
        }
        ReportRunService.requireAccess(report);
        String format = upper(in.format());
        String coverage = upper(in.coverage() == null ? "SNAPSHOT" : in.coverage());
        if (!FORMATS.contains(format) || !COVERAGES.contains(coverage)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "format is PDF, XLSX or CSV; coverage is " + String.join(", ", COVERAGES));
        }
        boolean active = in.active() == null || in.active();
        LocalTime at = LocalTime.parse(time);
        return new Valid(name, report, format, frequency, day, at, coverage, r.valid(), active,
                active ? ScheduleTiming.nextFromNow(frequency, day, at) : null);
    }

    private MapSqlParameterSource params(Valid v) {
        try {
            return new MapSqlParameterSource("name", v.name()).addValue("report", v.reportId()).addValue("format", v.format())
                    .addValue("frequency", v.frequency()).addValue("dow", "WEEKLY".equals(v.frequency()) ? v.day() : null)
                    .addValue("dom", "MONTHLY".equals(v.frequency()) ? v.day() : null).addValue("time", v.time())
                    .addValue("coverage", v.coverage()).addValue("recipients", json.writeValueAsString(v.recipients()))
                    .addValue("active", v.active()).addValue("next", v.next() == null ? null : java.sql.Timestamp.from(v.next()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Row row(ResultSet rs) throws SQLException {
        String frequency = rs.getString("frequency") == null ? "DAILY" : rs.getString("frequency");
        int day = "WEEKLY".equals(frequency) ? rs.getInt("day_of_week") : "MONTHLY".equals(frequency) ? rs.getInt("day_of_month") : 0;
        List<String> recipients;
        try {
            String text = rs.getString("recipients");
            recipients = text == null ? List.of() : List.of(json.readValue(text, String[].class));
        } catch (JsonProcessingException ex) {
            recipients = List.of();
        }
        java.sql.Time time = rs.getTime("run_time");
        java.sql.Timestamp next = rs.getTimestamp("next_run_at");
        return new Row(rs.getLong("id"), rs.getString("name"), rs.getString("report_code"), rs.getString("format"), frequency, day,
                time == null ? LocalTime.MIDNIGHT : time.toLocalTime(), rs.getString("coverage"), recipients, rs.getBoolean("active"),
                rs.getString("owner"), rs.getTimestamp("updated_at").toInstant(), next == null ? null : next.toInstant());
    }

    public static ScheduleView view(Row r) {
        return new ScheduleView(String.valueOf(r.id()), r.name(), r.reportId(), r.format(), r.frequency(), r.day(),
                r.time().format(DateTimeFormatter.ofPattern("HH:mm")), r.coverage(), String.join(", ", r.recipients()), r.active(), r.owner(),
                STAMP.format(r.updatedAt()), r.nextRunAt());
    }

    private static String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}
