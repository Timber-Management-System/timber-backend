package lk.timbertrack.felling.fr15_work_orders.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamInput;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-15 felling teams and the people who may coordinate felling. A team is never deleted: it is made inactive, which
 * takes it off the drop-downs (work orders and replanting) but keeps it on old records.
 */
@Service
public class TeamService {

    public static final String TABLE = "felling.teams";

    /** A team as work orders need it. */
    public record TeamRef(Long id, String code, String name, String leader, boolean active) {
    }

    /** A user who may coordinate felling or lead a team. */
    public record Person(Long id, String name) {
    }

    private static final String COLUMNS = """
            SELECT t.id, t.team_code, t.name, u.full_name AS leader, t.members, t.active, t.version
              FROM felling.teams t
              LEFT JOIN auth.users u ON u.id = t.leader_user_id
            """;

    /** Active users with a role that may update felling work (FORESTRY_SUPERVISOR, FIELD_TEAM, MANAGER), not ADMIN. */
    private static final String COORDINATORS = """
            SELECT DISTINCT u.id, u.full_name FROM auth.users u
              JOIN auth.user_roles ur ON ur.user_id = u.id
              JOIN auth.roles ro ON ro.id = ur.role_id AND ro.code <> 'ADMIN'
              JOIN auth.role_permissions rp ON rp.role_id = ur.role_id AND rp.area = 'TREES_FELLING' AND rp.can_update
             WHERE u.status = 'ACTIVE' ORDER BY u.full_name, u.id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;

    public TeamService(NamedParameterJdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Teams by code; inactive ones only when asked. */
    @Transactional(readOnly = true)
    public List<TeamView> list(boolean includeInactive) {
        return jdbc.query(COLUMNS + (includeInactive ? "" : " WHERE t.active") + " ORDER BY t.team_code", (rs, i) -> view(rs));
    }

    @Transactional(readOnly = true)
    public TeamView get(String codeOrId) {
        Long id = find(codeOrId).map(TeamRef::id).orElseThrow(() -> notFound(codeOrId));
        return jdbc.query(COLUMNS + " WHERE t.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).get(0);
    }

    /** Names for the coordinator and team leader drop-downs. */
    @Transactional(readOnly = true)
    public List<String> coordinators() {
        return people().stream().map(Person::name).distinct().toList();
    }

    /** A coordinator by full name (case ignored) or user id. */
    public Optional<Person> coordinator(String nameOrId) {
        if (nameOrId == null || nameOrId.isBlank()) {
            return Optional.empty();
        }
        String key = nameOrId.trim();
        return people().stream().filter(p -> p.name().equalsIgnoreCase(key) || String.valueOf(p.id()).equals(key)).findFirst();
    }

    /** A team by code (case ignored) or id, active or not. */
    public Optional<TeamRef> find(String codeOrId) {
        if (codeOrId == null || codeOrId.isBlank()) {
            return Optional.empty();
        }
        String key = codeOrId.trim();
        return jdbc.query("""
                SELECT t.id, t.team_code, t.name, u.full_name AS leader, t.active FROM felling.teams t
                  LEFT JOIN auth.users u ON u.id = t.leader_user_id
                 WHERE upper(t.team_code) = upper(:key) OR CAST(t.id AS text) = :key""",
                new MapSqlParameterSource("key", key), (rs, i) -> new TeamRef(rs.getLong("id"), rs.getString("team_code"),
                        rs.getString("name"), rs.getString("leader"), rs.getBoolean("active"))).stream().findFirst();
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    @Transactional
    public TeamView create(TeamInput in) {
        Person leader = checkLeader(in.leader());
        checkUnique(in, null);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO felling.teams (team_code, name, leader_user_id, members, active, created_by, updated_by)
                VALUES (:code, :name, :leader, :members, :active, :me, :me) RETURNING id""",
                params(in, leader).addValue("me", me), Long.class);
        TeamView out = get(String.valueOf(id));
        audit.record("CREATE", TABLE, id, null, out);
        return out;
    }

    @Transactional
    public TeamView update(String codeOrId, TeamInput in) {
        TeamRef current = find(codeOrId).orElseThrow(() -> notFound(codeOrId));
        long version = jdbc.queryForObject("SELECT version FROM felling.teams WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", current.id()), Long.class);
        if (in.version() == null) {
            throw new ApiException(WorkOrderErrorCode.INVALID_INPUT, "Give the current team version", Map.of("field", "version"));
        }
        if (in.version() != version) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This team was changed by someone else. Reload it and try again.");
        }
        Person leader = checkLeader(in.leader());
        checkUnique(in, current.id());
        boolean active = in.active() == null || in.active();
        if (current.active() && !active) {
            Long open = jdbc.queryForObject("SELECT count(*) FROM felling.work_orders WHERE team_id = :id AND status IN ('PLANNED', 'IN_PROGRESS')",
                    new MapSqlParameterSource("id", current.id()), Long.class);
            if (open != null && open > 0) {
                throw new ApiException(WorkOrderErrorCode.TEAM_IN_USE, current.code() + " still has " + open + " open work order(s)",
                        Map.of("field", "active"));
            }
        }
        TeamView before = get(String.valueOf(current.id()));
        jdbc.update("""
                UPDATE felling.teams SET team_code = :code, name = :name, leader_user_id = :leader, members = :members, active = :active,
                       version = version + 1, updated_at = now(), updated_by = :me WHERE id = :id""",
                params(in, leader).addValue("me", CurrentUser.idOrNull()).addValue("id", current.id()));
        TeamView after = get(String.valueOf(current.id()));
        audit.record("UPDATE", TABLE, current.id(), before, after);
        return after;
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private List<Person> people() {
        return jdbc.getJdbcTemplate().query(COORDINATORS, (rs, i) -> new Person(rs.getLong("id"), rs.getString("full_name")));
    }

    private Person checkLeader(String leader) {
        return coordinator(leader).orElseThrow(() -> new ApiException(WorkOrderErrorCode.UNKNOWN_COORDINATOR,
                leader + " can't lead a felling team", Map.of("field", "leader")));
    }

    private void checkUnique(TeamInput in, Long self) {
        Long same = jdbc.queryForObject("""
                SELECT count(*) FROM felling.teams WHERE (upper(team_code) = upper(:code) OR lower(name) = lower(:name))
                   AND (CAST(:self AS bigint) IS NULL OR id <> :self)""",
                new MapSqlParameterSource("code", in.code().trim()).addValue("name", in.name().trim()).addValue("self", self), Long.class);
        if (same != null && same > 0) {
            throw new ApiException(WorkOrderErrorCode.DUPLICATE_TEAM, "A team with this code or name already exists", Map.of("field", "code"));
        }
    }

    private static MapSqlParameterSource params(TeamInput in, Person leader) {
        return new MapSqlParameterSource("code", in.code().trim()).addValue("name", in.name().trim()).addValue("leader", leader.id())
                .addValue("members", in.members()).addValue("active", in.active() == null || in.active());
    }

    private static ApiException notFound(String codeOrId) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Team " + codeOrId + " was not found");
    }

    private static TeamView view(ResultSet rs) throws SQLException {
        return new TeamView(rs.getString("team_code"), rs.getString("name"), rs.getString("leader") == null ? "" : rs.getString("leader"),
                rs.getInt("members"), rs.getBoolean("active"), rs.getLong("version"));
    }
}
