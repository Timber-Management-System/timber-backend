package lk.timbertrack.felling.fr15_work_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.teams (FR-15 Work orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "teams", schema = "felling")
public class Team extends BaseEntity {

    @Column(name = "team_code", nullable = false)
    private String teamCode;

    @Column(name = "name")
    private String name;

    @Column(name = "leader_user_id")
    private Long leaderUserId; // FK -> auth.users

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public String getTeamCode() {
        return teamCode;
    }

    public void setTeamCode(String teamCode) {
        this.teamCode = teamCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getLeaderUserId() {
        return leaderUserId;
    }

    public void setLeaderUserId(Long leaderUserId) {
        this.leaderUserId = leaderUserId;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
