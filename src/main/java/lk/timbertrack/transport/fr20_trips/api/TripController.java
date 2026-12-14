package lk.timbertrack.transport.fr20_trips.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.service.TripService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-20 Trips: REST endpoints for transport.trips.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/trips")
@Tag(name = "FR-20 Trips")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List trips", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<TripResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Get one trip")
    public TripResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Create a trip", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public TripResponse create(@Validated(OnCreate.class) @RequestBody TripRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Update a trip", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public TripResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody TripRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/depart")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Truck leaves")
    public TripResponse depart(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.depart(id, body);
    }

    @PostMapping("/{id}/arrive")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Truck arrives")
    public TripResponse arrive(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.arrive(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.TRANSPORT, action = Action.APPROVE)
    @Operation(summary = "Cancel a planned trip")
    public TripResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/logs")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List the logs of one trip")
    public List<TripLogResponse> listLogs(@PathVariable Long id) {
        return service.listLogs(id);
    }

    @PostMapping("/{id}/logs")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Add a row to the logs of one trip")
    public TripLogResponse addTripLog(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody TripLogRequest request) {
        return service.addTripLog(id, request);
    }

    @GetMapping("/{id}/checkpoints")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List the checkpoints of one trip")
    public List<TripCheckpointResponse> listCheckpoints(@PathVariable Long id) {
        return service.listCheckpoints(id);
    }

    @PostMapping("/{id}/checkpoints")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Add a row to the checkpoints of one trip")
    public TripCheckpointResponse addTripCheckpoint(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody TripCheckpointRequest request) {
        return service.addTripCheckpoint(id, request);
    }
}
