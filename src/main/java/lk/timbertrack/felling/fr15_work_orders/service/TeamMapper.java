package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.Team;

/** Plain Java mapping between Team and its DTOs. Add a field here when you add a column. */
public final class TeamMapper {

    private TeamMapper() {
    }

    public static TeamResponse toResponse(Team e) {
        return new TeamResponse(
                e.getId(),
                e.getTeamCode(),
                e.getName(),
                e.getLeaderUserId(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TeamRequest r, Team e) {
        if (r.teamCode() != null) {
            e.setTeamCode(r.teamCode());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.leaderUserId() != null) {
            e.setLeaderUserId(r.leaderUserId());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
