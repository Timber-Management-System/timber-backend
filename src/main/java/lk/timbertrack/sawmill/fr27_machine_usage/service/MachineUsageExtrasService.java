package lk.timbertrack.sawmill.fr27_machine_usage.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.Utilisation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-27 utilisation report. Sessions and stops are cut to the period; a running one counts up to now. */
@Service
public class MachineUsageExtrasService {

    private static final String SQL = """
            WITH period AS (SELECT CAST(? AS timestamptz) AS a, CAST(? AS timestamptz) AS b),
            runs AS (
                SELECT s.machine_id, GREATEST(s.started_at, p.a) AS a, LEAST(COALESCE(s.ended_at, now()), p.b) AS b
                  FROM sawmill.machine_sessions s, period p
                 WHERE s.started_at < p.b AND COALESCE(s.ended_at, now()) > p.a),
            stops AS (
                SELECT d.machine_id, GREATEST(d.started_at, p.a) AS a, LEAST(COALESCE(d.ended_at, now()), p.b) AS b
                  FROM sawmill.machine_downtime d, period p
                 WHERE d.started_at < p.b AND COALESCE(d.ended_at, now()) > p.a)
            SELECT m.id, COALESCE(m.name, m.machine_code) AS name,
                   COALESCE((SELECT sum(extract(epoch FROM r.b - r.a)) FROM runs r WHERE r.machine_id = m.id), 0) AS run,
                   COALESCE((SELECT sum(extract(epoch FROM t.b - t.a)) FROM stops t WHERE t.machine_id = m.id), 0) AS down,
                   COALESCE((SELECT sum(extract(epoch FROM LEAST(r.b, t.b) - GREATEST(r.a, t.a)))
                               FROM runs r JOIN stops t ON t.machine_id = r.machine_id AND t.a < r.b AND t.b > r.a
                              WHERE r.machine_id = m.id), 0) AS overlap
              FROM sawmill.machines m
             WHERE m.status <> 'RETIRED'
             ORDER BY m.id
            """;

    private final JdbcTemplate jdbc;

    public MachineUsageExtrasService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** from and to are yyyy-MM-dd, both included; this month up to today when left out. */
    @Transactional(readOnly = true)
    public Utilisation utilisation(Map<String, String> params) {
        LocalDate to = date(params, "to", CompanyClock.today());
        LocalDate from = date(params, "from", to.withDayOfMonth(1));
        if (to.isBefore(from)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The to date is before the from date.");
        }
        Timestamp start = Timestamp.from(from.atStartOfDay(CompanyClock.ZONE).toInstant());
        Timestamp end = Timestamp.from(to.plusDays(1).atStartOfDay(CompanyClock.ZONE).toInstant());
        return new Utilisation(from, to, jdbc.query(SQL, (rs, i) -> {
            double run = rs.getDouble("run");
            double down = rs.getDouble("down");
            double productive = Math.max(0, run - rs.getDouble("overlap"));
            double total = productive + down;
            return new Utilisation.Machine(rs.getLong("id"), rs.getString("name"), hours(run), hours(down),
                    total == 0 ? null : BigDecimal.valueOf(productive * 100 / total).setScale(1, RoundingMode.HALF_UP));
        }, start, end));
    }

    private static LocalDate date(Map<String, String> params, String name, LocalDate fallback) {
        String value = params.get(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, name + " must be a date like 2026-01-31.");
        }
    }

    private static BigDecimal hours(double seconds) {
        return BigDecimal.valueOf(seconds / 3600).setScale(2, RoundingMode.HALF_UP);
    }
}
