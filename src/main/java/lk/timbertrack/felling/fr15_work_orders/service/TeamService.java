package lk.timbertrack.felling.fr15_work_orders.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.Team;
import lk.timbertrack.felling.fr15_work_orders.repository.TeamRepository;
import org.springframework.stereotype.Service;

/**
 * FR-15 Work orders: business logic for felling.teams.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TeamService extends CrudService<Team, TeamRequest, TeamResponse> {

    private static final Set<String> FILTERS = Set.of("teamCode", "name", "leaderUserId", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "teamCode", "name", "leaderUserId", "active");
    private static final Set<String> SEARCH = Set.of("teamCode", "name");

    public TeamService(TeamRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "felling.teams";
    }

    @Override
    protected Team newEntity() {
        return new Team();
    }

    @Override
    protected void apply(TeamRequest request, Team entity) {
        TeamMapper.apply(request, entity);
    }

    @Override
    protected TeamResponse toResponse(Team entity) {
        return TeamMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TeamRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(Team e, TeamRequest r) {
        // TODO(FR-15): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Team e, TeamRequest r) {
        // TODO(FR-15): block changes that the current status does not allow (for example after approval).
    }


}
