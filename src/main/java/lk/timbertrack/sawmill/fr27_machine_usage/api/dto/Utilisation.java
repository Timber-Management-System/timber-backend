package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Machine utilisation for a period. utilisationPct is productive hours (run time without the stops inside it) as a share
 * of productive plus downtime hours; null when the machine neither ran nor stopped.
 */
public record Utilisation(LocalDate from, LocalDate to, List<Machine> machines) {

    public record Machine(long machineId, String name, BigDecimal runHours, BigDecimal downtimeHours,
            BigDecimal utilisationPct) {
    }
}
