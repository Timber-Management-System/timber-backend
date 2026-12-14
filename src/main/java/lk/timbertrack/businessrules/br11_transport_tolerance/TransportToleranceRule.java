package lk.timbertrack.businessrules.br11_transport_tolerance;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * BR-11 transport tolerance: compares loaded m3 with received m3. Within the tolerance (default 2%) the trip is
 * MATCHED, otherwise FLAGGED for a manager to approve. It never blocks: it returns a result.
 */
public final class TransportToleranceRule {

    public static final BigDecimal DEFAULT_TOLERANCE_PCT = new BigDecimal("2.0");

    private TransportToleranceRule() {
    }

    public record Result(String status, BigDecimal differenceM3, BigDecimal differencePct) {
    }

    public static Result evaluate(BigDecimal expectedM3, BigDecimal receivedM3, BigDecimal tolerancePct) {
        BigDecimal tolerance = tolerancePct == null ? DEFAULT_TOLERANCE_PCT : tolerancePct;
        BigDecimal difference = receivedM3.subtract(expectedM3);
        BigDecimal pct = expectedM3.signum() == 0
                ? (receivedM3.signum() == 0 ? BigDecimal.ZERO : new BigDecimal("100"))
                : difference.abs().multiply(new BigDecimal("100")).divide(expectedM3, 2, RoundingMode.HALF_UP);
        String status = pct.compareTo(tolerance) <= 0 ? "MATCHED" : "FLAGGED";
        return new Result(status, difference.setScale(3, RoundingMode.HALF_UP), pct);
    }
}
