package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * A trip as the FR-22 arrival and reconciliation page shows it (frontend TransportTrip). status is derived from the
 * trip and its reconciliation: IN_TRANSIT, ARRIVED_PENDING (arrived, not reconciled), DISCREPANCY_FLAGGED (BR-11
 * outside tolerance) or RECONCILED_MATCHED (within tolerance, or a flagged difference that was approved).
 * volumeTolerancePct: the BR-11 volume tolerance the server reconciles with (admin setting, FR-58); any missing log
 * also flags the trip.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransportTripView(
        String id,
        String tripCode,
        String vehicleNo,
        String driverName,
        String driverPhone,
        String permitRef,
        String originSite,
        String destinationMill,
        String routeLabel,
        Instant departedAt,
        Instant etaAt,
        Instant arrivedAt,
        Integer odometerKm,
        String arrivalNote,
        String sawmillReceiver,
        boolean onTime,
        String status,
        List<Checkpoint> checkpoints,
        List<Log> logs,
        Reconciliation reconciliation,
        BigDecimal volumeTolerancePct) {

    /** kind: ORIGIN, CHECKPOINT_1, CHECKPOINT_2 or DESTINATION. status: PENDING, ACTIVE (the next to pass) or PASSED. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Checkpoint(String id, int stepNumber, String kind, String name, String location, String status, Instant passedAt,
            String officerName, String gpsCoords, String note) {
    }

    /** logId = the log's tag number. barkBasis: the volume is measured under bark (BR-13). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Log(String logId, String species, BigDecimal volumeM3, String barkBasis, Instant loadedAt, boolean received,
            Instant scannedAt, String scannedBy) {
    }

    /** status: MATCHED or FLAGGED (an approved difference shows as MATCHED). varianceVolumeM3 = loaded - received. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Reconciliation(Instant submittedAt, String submittedBy, String status, String investigationCategory,
            String investigationNote, List<String> missingLogIds, int loadedCount, int receivedCount, BigDecimal loadedVolumeM3,
            BigDecimal receivedVolumeM3, int varianceCount, BigDecimal varianceVolumeM3) {
    }
}
