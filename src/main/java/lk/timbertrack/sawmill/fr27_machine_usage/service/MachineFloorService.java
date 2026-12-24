package lk.timbertrack.sawmill.fr27_machine_usage.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineFloor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-27 page: machines, their running sessions and downtime. A machine runs one session at a time. */
@Service
public class MachineFloorService {

    private static final Set<String> REASONS = Set.of("breakdown", "blade-change", "power-cut", "maintenance", "other");

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public MachineFloorService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public MachineFloor.View view() {
        List<MachineFloor.Machine> machines = jdbc.query("""
                SELECT m.id, COALESCE(m.name, m.machine_code) AS name, m.type, m.status,
                       COALESCE((SELECT sum(s.run_hours) FROM sawmill.machine_sessions s
                                  WHERE s.machine_id = m.id AND s.started_at >= date_trunc('month', now())), 0) AS hours
                  FROM sawmill.machines m WHERE m.status <> 'RETIRED' ORDER BY m.id
                """, (rs, i) -> new MachineFloor.Machine(rs.getLong("id"), rs.getString("name"), rs.getString("type"),
                        rs.getString("status").equals("ACTIVE") ? "active" : "under-maintenance",
                        rs.getBigDecimal("hours")));
        // The latest sessions and downtime, plus anything still running.
        List<MachineFloor.Session> sessions = jdbc.query("""
                SELECT s.id, s.machine_id, u.full_name, o.order_no, s.started_at, s.ended_at
                  FROM sawmill.machine_sessions s
                  LEFT JOIN auth.users u ON u.id = s.operator_id
                  LEFT JOIN sawmill.processing_orders o ON o.id = s.order_id
                 WHERE s.started_at IS NOT NULL
                 ORDER BY (s.ended_at IS NULL) DESC, s.started_at DESC LIMIT 200
                """, (rs, i) -> new MachineFloor.Session(rs.getLong("id"), rs.getLong("machine_id"),
                        rs.getString("full_name"), rs.getString("order_no"), instant(rs, "started_at"),
                        instant(rs, "ended_at")));
        List<MachineFloor.Downtime> downtime = jdbc.query("""
                SELECT id, machine_id, reason_code, planned, started_at, ended_at, note
                  FROM sawmill.machine_downtime WHERE started_at IS NOT NULL ORDER BY started_at DESC LIMIT 200
                """, (rs, i) -> new MachineFloor.Downtime(rs.getLong("id"), rs.getLong("machine_id"),
                        rs.getString("reason_code"), rs.getBoolean("planned"), instant(rs, "started_at"),
                        instant(rs, "ended_at"), rs.getString("note")));
        List<String> operators = jdbc.queryForList(
                "SELECT full_name FROM auth.users WHERE status = 'ACTIVE' AND customer_id IS NULL ORDER BY full_name",
                String.class);
        List<String> orders = jdbc.queryForList("""
                SELECT order_no FROM sawmill.processing_orders
                 WHERE status IN ('NOT_STARTED', 'IN_PROGRESS') ORDER BY order_no DESC
                """, String.class);
        return new MachineFloor.View(machines, sessions, downtime, operators, orders);
    }

    @Transactional
    public MachineFloor.View addMachine(MachineFloor.NewMachine in) {
        String name = in.name() == null ? "" : in.name().trim();
        if (name.isEmpty()) {
            throw invalid("Enter the machine name.");
        }
        if (jdbc.queryForObject("SELECT count(*) FROM sawmill.machines WHERE lower(name) = lower(?)", Integer.class,
                name) > 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "A machine named " + name + " already exists.");
        }
        Long user = CurrentUser.idOrNull();
        long id = jdbc.queryForObject("""
                INSERT INTO sawmill.machines (machine_code, name, type, status, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, references.next("MC"), name,
                in.type() == null || in.type().isBlank() ? "Other" : in.type().trim(),
                "under-maintenance".equals(in.status()) ? "UNDER_MAINTENANCE" : "ACTIVE", user, user);
        audit.record("CREATE", "sawmill.machines", id, null, in);
        return view();
    }

    @Transactional
    public MachineFloor.View start(MachineFloor.NewSession in) {
        // The row lock stops two users starting the same machine at once.
        List<String> status = jdbc.queryForList("SELECT status FROM sawmill.machines WHERE id = ? FOR UPDATE",
                String.class, in.machineId());
        if (status.isEmpty()) {
            throw new NotFoundException("sawmill.machines", in.machineId());
        }
        if (!status.get(0).equals("ACTIVE")) {
            throw invalid("This machine is under maintenance.");
        }
        if (jdbc.queryForObject(
                "SELECT count(*) FROM sawmill.machine_sessions WHERE machine_id = ? AND ended_at IS NULL",
                Integer.class, in.machineId()) > 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "This machine is already running.");
        }
        List<Long> operator = jdbc.queryForList("SELECT id FROM auth.users WHERE full_name = ? ORDER BY id",
                Long.class, in.operator());
        if (operator.isEmpty()) {
            throw invalid("Choose the operator.");
        }
        List<Long> order = jdbc.queryForList("""
                SELECT id FROM sawmill.processing_orders WHERE order_no = ? AND status IN ('NOT_STARTED', 'IN_PROGRESS')
                """, Long.class, in.orderNo());
        if (order.isEmpty()) {
            throw invalid("Choose a released processing order.");
        }
        Long user = CurrentUser.idOrNull();
        long id = jdbc.queryForObject("""
                INSERT INTO sawmill.machine_sessions (machine_id, order_id, operator_id, started_at, created_by, updated_by)
                VALUES (?, ?, ?, now(), ?, ?) RETURNING id
                """, Long.class, in.machineId(), order.get(0), operator.get(0), user, user);
        audit.record("CREATE", "sawmill.machine_sessions", id, null, in);
        return view();
    }

    @Transactional
    public MachineFloor.View stop(long sessionId) {
        int stopped = jdbc.update("""
                UPDATE sawmill.machine_sessions
                   SET ended_at = now(), run_hours = round((extract(epoch FROM now() - started_at) / 3600)::numeric, 2),
                       version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ? AND ended_at IS NULL
                """, CurrentUser.idOrNull(), sessionId);
        if (stopped == 0) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This session is not running.");
        }
        audit.record("STOP", "sawmill.machine_sessions", sessionId, "RUNNING", "COMPLETED");
        return view();
    }

    @Transactional
    public MachineFloor.View addDowntime(MachineFloor.NewDowntime in) {
        if (in.reason() == null || !REASONS.contains(in.reason())) {
            throw invalid("Choose the reason.");
        }
        if (in.startAt() == null || in.endAt() == null || !in.endAt().isAfter(in.startAt())) {
            throw invalid("The end time must be after the start time.");
        }
        if (jdbc.queryForObject("SELECT count(*) FROM sawmill.machines WHERE id = ?", Integer.class,
                in.machineId()) == 0) {
            throw new NotFoundException("sawmill.machines", in.machineId());
        }
        Long user = CurrentUser.idOrNull();
        long id = jdbc.queryForObject("""
                INSERT INTO sawmill.machine_downtime (machine_id, started_at, ended_at, reason_code, planned, note,
                       created_by, updated_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, in.machineId(), Timestamp.from(in.startAt()), Timestamp.from(in.endAt()), in.reason(),
                in.planned(), in.notes(), user, user);
        audit.record("CREATE", "sawmill.machine_downtime", id, null, in);
        return view();
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    private static ApiException invalid(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }
}
