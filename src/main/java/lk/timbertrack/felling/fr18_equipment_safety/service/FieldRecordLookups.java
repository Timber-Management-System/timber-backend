package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.FieldRecordNames;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Read-only lookups the FR-18 pages need next to the stored ids: the work order number and site, people's names,
 * workers by employee number, and the incident history. Also the shift-time arithmetic shared by equipment and labour.
 */
@Component
public class FieldRecordLookups {

    private static final BigDecimal QUARTERS = new BigDecimal("4");

    private final NamedParameterJdbcTemplate jdbc;

    public FieldRecordLookups(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** The work order, its site and the names of the people behind a record, in one query. */
    public FieldRecordNames names(Long workOrderId, Long recordedBy, Long editedBy, Long approvedBy, Long voidedBy) {
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("wo", workOrderId, Types.BIGINT).addValue("rec", recordedBy, Types.BIGINT)
                .addValue("ed", editedBy, Types.BIGINT).addValue("ap", approvedBy, Types.BIGINT).addValue("vo", voidedBy, Types.BIGINT);
        return jdbc.queryForObject("""
                SELECT wo.wo_no, s.site_code, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_name,
                       (SELECT full_name FROM auth.users WHERE id = :rec) AS rec,
                       (SELECT full_name FROM auth.users WHERE id = :ed) AS ed,
                       (SELECT full_name FROM auth.users WHERE id = :ap) AS ap,
                       (SELECT full_name FROM auth.users WHERE id = :vo) AS vo
                  FROM (SELECT 1) one
                  LEFT JOIN felling.work_orders wo ON wo.id = :wo
                  LEFT JOIN site.lots lo ON lo.id = wo.lot_id
                  LEFT JOIN site.sites s ON s.id = lo.site_id
                """, p, (rs, i) -> new FieldRecordNames(rs.getString("wo_no"), rs.getString("site_code"), rs.getString("site_name"),
                rs.getString("rec"), rs.getString("ed"), rs.getString("ap"), rs.getString("vo")));
    }

    /** A worker's employee number and name. */
    public record Worker(Long id, String code, String name) {
    }

    public Optional<Worker> worker(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jdbc.query("SELECT id, worker_code, full_name FROM finance.workers WHERE id = :id", Map.of("id", id),
                (rs, i) -> new Worker(rs.getLong("id"), rs.getString("worker_code"), rs.getString("full_name"))).stream().findFirst();
    }

    /** 422 UNKNOWN_WORKER when no worker has this employee number. */
    public Long workerIdByCode(String code) {
        return jdbc.query("SELECT id FROM finance.workers WHERE upper(worker_code) = upper(:code)", Map.of("code", code.trim()),
                (rs, i) -> rs.getLong("id")).stream().findFirst()
                .orElseThrow(() -> new ApiException(EquipmentSafetyErrorCode.UNKNOWN_WORKER, "No worker has the employee number "
                        + code.trim(), Map.of("field", "workerCode")));
    }

    /** The incident's history, oldest first, with the names of the people. */
    public List<SafetyIncidentResponse.HistoryEntry> incidentHistory(Long incidentId) {
        return jdbc.query("""
                SELECT e.action, u.full_name, COALESCE(e.at, e.created_at) AS at, e.note
                  FROM felling.safety_incident_events e LEFT JOIN auth.users u ON u.id = e.by_user
                 WHERE e.incident_id = :id ORDER BY e.id
                """, Map.of("id", incidentId), (rs, i) -> new SafetyIncidentResponse.HistoryEntry(rs.getString("action"),
                rs.getString("full_name"), rs.getTimestamp("at").toInstant(), rs.getString("note")));
    }

    // ---- shift times --------------------------------------------------------------------------------------------

    /** The moment a shift time on a work date happened (company time zone). */
    static Instant at(LocalDate date, LocalTime time) {
        return date == null || time == null ? null : date.atTime(time).atZone(CompanyClock.ZONE).toInstant();
    }

    /** The time of day of a stored moment (company time zone), e.g. 07:30. */
    public static LocalTime timeOf(Instant at) {
        return at == null ? null : at.atZone(CompanyClock.ZONE).toLocalTime();
    }

    /** Hours between two times on the same day, rounded to a quarter hour; 400 when the end is not after the start. */
    static BigDecimal hoursBetween(LocalTime start, LocalTime end, String field) {
        if (!end.isAfter(start)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The end time must be after the start time",
                    Map.of("field", field));
        }
        BigDecimal minutes = BigDecimal.valueOf(Duration.between(start, end).toMinutes());
        return minutes.multiply(QUARTERS).divide(BigDecimal.valueOf(60), 0, RoundingMode.HALF_UP).divide(QUARTERS, 2, RoundingMode.UNNECESSARY);
    }
}
