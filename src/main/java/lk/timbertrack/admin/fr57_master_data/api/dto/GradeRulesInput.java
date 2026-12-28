package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** A proposed set of limits: one entry for every active sawn timber grade. */
public record GradeRulesInput(@NotEmpty List<@Valid GradeRule> rules) {
}
