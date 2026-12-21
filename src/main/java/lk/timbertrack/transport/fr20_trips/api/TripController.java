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
import lk.timbertrack.transport.fr20_trips.api.dto.TripFormOptionsView;
import lk.timbertrack.transport.fr20_trips.api.dto.TripInput;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripView;
import lk.timbertrack.transport.fr20_trips.service.TripPageService;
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
 * The list, one trip, form options, create (save or dispatch) and depart answer in the shape the trips pages use
 * ({@link TripPageService}). Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/trips")
@Tag(name = "FR-20 Trips")
public class TripController {

    private final TripService service;
    private final TripPageService page;

    public TripController(TripService service, TripPageService page) {
        this.service = service;
        this.page = page;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List trips", description = "Newest departure first. 1-based paging: page, pageSize (max 100), sort=field,asc|desc, "
            + "q=trip, vehicle, driver, permit or delivery note, status, origin (site name). Cancelled trips only with status=CANCELLED.")
    public PageResponse<TripView> list(@ParameterObject PageQuery query, @RequestParam Map<String, String> params) {
        return page.list(query, params);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Create trip drop-downs", description = "Vehicles (serviceUpToDate), drivers (licence expiry), origin sites, "
            + "destinations (yards and mills), logs free to load, and a preview of the next trip and delivery note numbers.")
    public TripFormOptionsView formOptions() {
        return page.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Get one trip")
    public TripView get(@PathVariable Long id) {
        return page.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Save or dispatch a trip", description = "dispatch=false saves a PLANNED trip that reserves its logs. dispatch=true "
            + "also runs the BR-04 checks and sends it IN_TRANSIT with its delivery note. 404 VEHICLE_OR_DRIVER_NOT_FOUND, "
            + "409 LOG_UNAVAILABLE (details.logIds), 409 DISPATCH_CHECKS_FAILED (details.failed: permit, licence, service, logs), "
            + "422 UNKNOWN_SITE, 422 PERMIT_NOT_FOUND.")
    public TripView create(@Validated @RequestBody TripInput request) {
        return page.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Update a trip", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public TripResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody TripRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/depart")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Dispatch a saved trip", description = "The same checks as dispatching from the create page. 409 DISPATCH_CHECKS_FAILED.")
    public TripView depart(@PathVariable Long id) {
        return page.depart(id);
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
