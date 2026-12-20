package lk.timbertrack.transport.fr22_reconciliation.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ArrivalRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.CheckpointPassRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.LogScanRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconcileRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.TransportTripView;
import lk.timbertrack.transport.fr22_reconciliation.service.TransportTripService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-22 Arrival and reconciliation, per trip, as the page uses it. Every change answers with the whole trip.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/reconciliation/trips")
@Tag(name = "FR-22 Arrival and reconciliation")
public class TransportTripController {

    private final TransportTripService service;

    public TransportTripController(TransportTripService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Trips on the road or arrived", description = "Latest departure first, with checkpoints, logs and the latest "
            + "reconciliation. status: IN_TRANSIT, ARRIVED_PENDING, DISCREPANCY_FLAGGED, RECONCILED_MATCHED. q=trip, vehicle, driver, permit.")
    public PageResponse<TransportTripView> list(@ParameterObject PageQuery page) {
        return service.list(page);
    }

    @GetMapping("/{tripId}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "One trip")
    public TransportTripView get(@PathVariable Long tripId) {
        return service.get(tripId);
    }

    @PostMapping("/{tripId}/checkpoints/{checkpointId}/pass")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Clear a checkpoint", description = "409 NOT_IN_TRANSIT, 409 CHECKPOINT_PASSED, 404 CHECKPOINT_NOT_FOUND.")
    public TransportTripView pass(@PathVariable Long tripId, @PathVariable Long checkpointId, @Validated @RequestBody CheckpointPassRequest body) {
        return service.passCheckpoint(tripId, checkpointId, body);
    }

    @PostMapping("/{tripId}/arrive")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Confirm arrival at the sawmill", description = "Trip DELIVERED; if no log was scanned yet every log is marked "
            + "received. 409 NOT_IN_TRANSIT, 422 INVALID_INPUT (odometerKm).")
    public TransportTripView arrive(@PathVariable Long tripId, @Validated @RequestBody ArrivalRequest body) {
        return service.arrive(tripId, body);
    }

    @PatchMapping("/{tripId}/logs/{logId}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Scan a log in or mark it missing", description = "logId = the log's tag number. Without received the mark "
            + "flips. 409 NOT_ARRIVED, 409 ALREADY_RECONCILED, 404 LOG_NOT_ON_TRIP.")
    public TransportTripView scan(@PathVariable Long tripId, @PathVariable String logId, @Validated @RequestBody(required = false) LogScanRequest body) {
        return service.scanLog(tripId, logId, body);
    }

    @PostMapping("/{tripId}/reconcile")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Submit the reconciliation (BR-11)", description = "Counts and volumes come from the scanned logs. MATCHED, or "
            + "FLAGGED (outside the transport tolerance or any log missing) which moves the trip to DISCREPANCY. 409 NOT_ARRIVED, "
            + "409 ALREADY_RECONCILED.")
    public TransportTripView reconcile(@PathVariable Long tripId, @Validated @RequestBody ReconcileRequest body) {
        return service.reconcile(tripId, body);
    }
}
