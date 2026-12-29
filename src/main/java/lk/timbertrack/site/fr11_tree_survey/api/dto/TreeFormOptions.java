package lk.timbertrack.site.fr11_tree_survey.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** S-03.3 drop-downs: active species with their BR-02 flag, the open lots (FR-10), and the volume estimate settings. */
public record TreeFormOptions(List<SpeciesOption> species, List<LotOption> lots, BigDecimal formFactor, int roundingScale) {

    public record SpeciesOption(String code, String name, boolean protectedSpecies) {
    }

    public record LotOption(String id, String label) {
    }
}
