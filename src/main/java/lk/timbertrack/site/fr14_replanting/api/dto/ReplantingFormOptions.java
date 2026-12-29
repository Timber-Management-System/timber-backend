package lk.timbertrack.site.fr14_replanting.api.dto;

import java.util.List;

/** S-03.6 drop-downs: lots (FR-10, closed ones too: planting follows felling), active teams (FR-15), species (FR-57), supervisors. */
public record ReplantingFormOptions(List<Option> lots, List<Team> teams, List<String> species, List<String> supervisors) {

    public record Option(String id, String label) {
    }

    public record Team(String id, String name, String leader) {
    }
}
