package lk.timbertrack.reporting.fr54_traceability_audit.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * FR-54 trace graph (the frontend's TraceabilityData): PERMIT → TREE → LOG → PRODUCTION order → BATCH → INVOICE →
 * CUSTOMER. Each node lists its parents, so the page can trace any record backward and forward. rows is the
 * permit-to-sale reconciliation the CSV and PDF carry.
 */
public record TraceabilityData(List<Node> nodes, BigDecimal tolerancePercent, List<Reconciliation> rows) {

    /**
     * kind: PERMIT, TREE, LOG, PRODUCTION, BATCH, INVOICE or CUSTOMER. m3: PERMIT quota, LOG felled volume, BATCH sawn
     * volume. LOG only: loadedM3 on the truck and receivedM3 at the mill (absent until received).
     */
    public record Node(String id, String kind, String label, String sub, LocalDate date, List<String> parents, BigDecimal m3,
            BigDecimal loadedM3, BigDecimal receivedM3) {
    }

    /**
     * One permit's mass balance. status: OVER_QUOTA (felled above the quota), INVESTIGATION (loaded vs received beyond
     * the BR-11 tolerance), IN_TRANSIT (logs not received yet) or RECONCILED.
     */
    public record Reconciliation(String permit, String site, BigDecimal quotaM3, BigDecimal felledM3, BigDecimal receivedM3,
            BigDecimal inTransitM3, BigDecimal sawnInputM3, BigDecimal outputM3, BigDecimal soldM3, BigDecimal inYardM3,
            BigDecimal transportDiffM3, BigDecimal transportDiffPct, String status) {
    }
}
