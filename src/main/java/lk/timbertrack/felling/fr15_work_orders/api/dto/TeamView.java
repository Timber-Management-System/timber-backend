package lk.timbertrack.felling.fr15_work_orders.api.dto;

/** A felling team; {@code id} is the team code (the frontend's FellingTeam). */
public record TeamView(String id, String name, String leader, int members, boolean active, long version) {
}
