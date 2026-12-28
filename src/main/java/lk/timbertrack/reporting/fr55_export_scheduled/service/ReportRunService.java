package lk.timbertrack.reporting.fr55_export_scheduled.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.finance.fr49_profitability.service.ProfitAccess;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.DownloadInput;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.RunView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-55 runs: renders a scheduled report through its {@link ReportRenderer}, keeps the file on the run, e-mails it to
 * the schedule's recipients and records DELIVERED or FAILED. A failed scheduled run is retried by the job, at most 3
 * attempts in all. Errors: NOT_AVAILABLE (no renderer for the report yet), RENDER_FAILED, MAILBOX_FULL, MAIL_FAILED.
 */
@Service
public class ReportRunService {

    public static final String TABLE = "reporting.report_runs";
    public static final int MAX_ATTEMPTS = 3;
    public static final String SCHEDULER = "Scheduler";
    private static final Logger log = LoggerFactory.getLogger(ReportRunService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm").withZone(CompanyClock.ZONE);

    private static final String SELECT = """
            SELECT r.id, r.schedule_id, r.report_code, r.format, r.status, r.recipients, r.row_count, r.size_bytes, r.error, r.attempts,
                   r.created_at, r.parameters->>'from' AS cover_from, r.parameters->>'to' AS cover_to, u.full_name AS by_name
              FROM reporting.report_runs r
              LEFT JOIN auth.users u ON u.id = r.requested_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final ScheduleService schedules;
    private final Map<String, ReportRenderer> renderers;
    private final ObjectProvider<JavaMailSender> mail;
    private final AuditService audit;
    private final String from;
    private final TransactionTemplate separate;

    public ReportRunService(NamedParameterJdbcTemplate jdbc, ScheduleService schedules, List<ReportRenderer> renderers,
            ObjectProvider<JavaMailSender> mail, AuditService audit, PlatformTransactionManager transactions,
            @Value("${timbertrack.auth.mail-from:TimberTrack <no-reply@timbertrack.local>}") String from) {
        this.jdbc = jdbc;
        this.schedules = schedules;
        this.renderers = renderers.stream().collect(Collectors.toMap(ReportRenderer::reportId, Function.identity()));
        this.mail = mail;
        this.audit = audit;
        this.from = from;
        this.separate = new TransactionTemplate(transactions);
        this.separate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** The reports the server can produce now. */
    public List<String> available() {
        return renderers.keySet().stream().sorted().toList();
    }

    /** Every run, newest first (at most 200). */
    @Transactional(readOnly = true)
    public List<RunView> list() {
        return jdbc.query(SELECT + " ORDER BY r.created_at DESC, r.id DESC LIMIT 200", Map.of(), (rs, i) -> view(rs));
    }

    @Transactional(readOnly = true)
    public RunView get(long id) {
        List<RunView> rows = jdbc.query(SELECT + " WHERE r.id = :id", Map.of("id", id), (rs, i) -> view(rs));
        if (rows.isEmpty()) {
            throw new NotFoundException("report run", id);
        }
        return rows.get(0);
    }

    /** "Run now" and "Retry": a new run of the schedule, by the signed-in user, paused or not. */
    @Transactional
    public RunView runNow(long scheduleId) {
        long run = start(schedules.load(scheduleId), CurrentUser.requireId());
        requireAccess(get(run).reportId());
        attempt(run);
        RunView view = get(run);
        audit.record("RUN", TABLE, run, null, Map.of("scheduleId", scheduleId, "status", view.status()));
        return view;
    }

    /** "Export now": notes a file the browser built itself. No file is kept and nothing is e-mailed. */
    @Transactional
    public RunView recordDownload(DownloadInput in) {
        if (!ScheduleService.REPORTS.contains(in.reportId())) {
            throw new ApiException(ExportErrorCode.INVALID_REPORT, "Not a report in the catalog: " + in.reportId());
        }
        long user = CurrentUser.requireId();
        Long run = jdbc.queryForObject("""
                INSERT INTO reporting.report_runs (report_code, format, recipients, status, row_count, size_bytes, requested_by,
                       started_at, finished_at, created_by, updated_by)
                VALUES (:report, :format, '', 'DELIVERED', :rows, :size, :user, now(), now(), :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("report", in.reportId()).addValue("format", in.format())
                .addValue("rows", in.rows()).addValue("size", in.sizeBytes()).addValue("user", user), Long.class);
        audit.record("EXPORT", TABLE, run, null, Map.of("reportId", in.reportId(), "format", in.format(), "rows", in.rows()));
        return get(run);
    }

    /** The job: runs every due schedule, then retries scheduled runs that failed (at most 3 attempts). */
    public int runDue() {
        int done = 0;
        List<Long> due = jdbc.queryForList("""
                SELECT id FROM reporting.report_schedules WHERE active AND next_run_at <= now() ORDER BY next_run_at, id
                """, Map.of(), Long.class);
        for (Long id : due) {
            try {
                separate.executeWithoutResult(status -> {
                    long run = start(schedules.load(id), null);
                    attempt(run);
                    schedules.moveForward(id);
                });
                done++;
            } catch (RuntimeException ex) {
                log.warn("Report schedule {} could not run: {}", id, ex.getMessage());
            }
        }
        List<Long> retries = jdbc.queryForList("""
                SELECT id FROM reporting.report_runs
                 WHERE status = 'FAILED' AND requested_by IS NULL AND schedule_id IS NOT NULL AND attempts < :max
                   AND COALESCE(error, '') <> 'NOT_AVAILABLE' AND finished_at < now() - interval '10 minutes'
                   AND created_at > now() - interval '1 day'
                 ORDER BY id
                """, Map.of("max", MAX_ATTEMPTS), Long.class);
        for (Long run : retries) {
            try {
                separate.executeWithoutResult(status -> attempt(run));
                done++;
            } catch (RuntimeException ex) {
                log.warn("Report run {} retry failed: {}", run, ex.getMessage());
            }
        }
        return done;
    }

    private long start(ScheduleService.Row s, Long by) {
        LocalDate[] range = ScheduleTiming.coverage(s.coverage() == null ? "SNAPSHOT" : s.coverage(), CompanyClock.today());
        return jdbc.queryForObject("""
                INSERT INTO reporting.report_runs (schedule_id, report_code, parameters, requested_by, scheduled_for, status, format, recipients,
                                                   attempts, created_by, updated_by)
                VALUES (:schedule, :report, jsonb_build_object('from', :from, 'to', :to, 'scheduleName', :name), :by, now(), 'RUNNING', :format,
                        :recipients, 0, :by, :by)
                RETURNING id
                """, new MapSqlParameterSource("schedule", s.id()).addValue("report", s.reportId()).addValue("from", range[0].toString())
                .addValue("to", range[1].toString()).addValue("name", s.name()).addValue("by", by).addValue("format", s.format())
                .addValue("recipients", String.join(", ", s.recipients())), Long.class);
    }

    /** One attempt: render, keep the file, e-mail it. Never throws for a report or mail problem: the run records it. */
    void attempt(long id) {
        Map<String, Object> run = jdbc.queryForMap("""
                SELECT report_code, format, recipients, parameters->>'from' AS cover_from, parameters->>'to' AS cover_to,
                       parameters->>'scheduleName' AS name
                  FROM reporting.report_runs WHERE id = :id FOR UPDATE
                """, Map.of("id", id));
        jdbc.update("UPDATE reporting.report_runs SET attempts = attempts + 1, started_at = now(), status = 'RUNNING', error = NULL, "
                + "updated_at = now(), version = version + 1 WHERE id = :id", Map.of("id", id));
        String report = (String) run.get("report_code");
        ReportRenderer renderer = renderers.get(report);
        if (renderer == null) {
            finish(id, "FAILED", "NOT_AVAILABLE");
            return;
        }
        ReportExport.Format format = ReportExport.Format.valueOf((String) run.get("format"));
        LocalDate coverFrom = LocalDate.parse((String) run.get("cover_from"));
        LocalDate coverTo = LocalDate.parse((String) run.get("cover_to"));
        ReportRenderer.Rendered file;
        try {
            file = separate.execute(status -> renderer.render(format, coverFrom, coverTo));
        } catch (RuntimeException ex) {
            log.warn("Report run {} ({}) could not be rendered: {}", id, report, ex.toString());
            finish(id, "FAILED", "RENDER_FAILED");
            return;
        }
        jdbc.update("""
                UPDATE reporting.report_runs SET content = :content, file_name = :name, content_type = :type, size_bytes = :size, row_count = :rows
                 WHERE id = :id
                """, new MapSqlParameterSource("content", file.content()).addValue("name", file.fileName()).addValue("type", file.contentType())
                .addValue("size", file.content().length).addValue("rows", file.rows()).addValue("id", id));
        String error = send((String) run.get("recipients"), (String) run.get("name"), coverFrom, coverTo, file);
        finish(id, error == null ? "DELIVERED" : "FAILED", error);
    }

    /** null when sent; else MAILBOX_FULL or MAIL_FAILED. */
    private String send(String recipients, String name, LocalDate coverFrom, LocalDate coverTo, ReportRenderer.Rendered file) {
        JavaMailSender sender = mail.getIfAvailable();
        List<String> to = ScheduleTiming.recipients(recipients).valid();
        if (sender == null || to.isEmpty()) {
            return "MAIL_FAILED";
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to.toArray(String[]::new));
            helper.setSubject("TimberTrack report: " + name);
            String period = coverFrom.equals(coverTo) ? coverTo.toString() : coverFrom + " to " + coverTo;
            helper.setText("The report \"" + name + "\" for " + period + " is attached (" + file.rows() + " rows).\n\n"
                    + "You receive this because you are on the schedule's recipient list. Ask the schedule's owner to change it.\n\nTimberTrack");
            helper.addAttachment(file.fileName(), new ByteArrayResource(file.content()), file.contentType());
            sender.send(message);
            return null;
        } catch (MailException | MessagingException ex) {
            String text = String.valueOf(ex.getMessage()).toLowerCase(Locale.ROOT);
            log.warn("Report e-mail failed: {}", ex.getMessage());
            return text.contains("552") || text.contains("mailbox full") || text.contains("quota") ? "MAILBOX_FULL" : "MAIL_FAILED";
        }
    }

    private void finish(long id, String status, String error) {
        jdbc.update("UPDATE reporting.report_runs SET status = :status, error = :error, finished_at = now(), updated_at = now() WHERE id = :id",
                new MapSqlParameterSource("status", status).addValue("error", error).addValue("id", id));
    }

    /** Margins are confidential: a profitability report is only for those who may see the screen (FR-49). */
    static void requireAccess(String reportId) {
        if ("profitability".equals(reportId)) {
            ProfitAccess.requireReader();
        }
    }

    /** The run's file: name, type and bytes. 404 until a file was produced. */
    @Transactional(readOnly = true)
    public ReportRenderer.Rendered file(long id) {
        List<ReportRenderer.Rendered> rows = jdbc.query("""
                SELECT content, file_name, content_type, COALESCE(row_count, 0) AS row_count FROM reporting.report_runs
                 WHERE id = :id AND content IS NOT NULL
                """, Map.of("id", id), (rs, i) -> new ReportRenderer.Rendered(rs.getBytes("content"), rs.getString("file_name"),
                rs.getString("content_type"), rs.getInt("row_count")));
        if (rows.isEmpty()) {
            throw new NotFoundException("report file for run", id);
        }
        requireAccess(get(id).reportId());
        return rows.get(0);
    }

    private static RunView view(ResultSet rs) throws SQLException {
        Integer rows = (Integer) rs.getObject("row_count");
        Integer size = (Integer) rs.getObject("size_bytes");
        long schedule = rs.getLong("schedule_id");
        String scheduleId = rs.wasNull() ? null : String.valueOf(schedule);
        Timestamp at = rs.getTimestamp("created_at");
        return new RunView(String.valueOf(rs.getLong("id")), scheduleId, rs.getString("report_code"), rs.getString("format"),
                STAMP.format(at.toInstant()), rs.getString("status"), rs.getString("recipients") == null ? "" : rs.getString("recipients"), rows,
                size == null ? null : Math.max(1, (int) Math.round(size / 1024.0)), rs.getString("error"),
                rs.getString("by_name") == null ? SCHEDULER : rs.getString("by_name"), rs.getInt("attempts"), rs.getString("cover_from"),
                rs.getString("cover_to"));
    }
}
