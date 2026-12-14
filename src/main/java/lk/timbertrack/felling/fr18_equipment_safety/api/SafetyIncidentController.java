package lk.timbertrack.felling.fr18_equipment_safety.api;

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
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventResponse;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentResponse;
import lk.timbertrack.felling.fr18_equipment_safety.service.SafetyIncidentService;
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
 * FR-18 Equipment, labour and safety: REST endpoints for felling.safety_incidents.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling/safety-incidents")
@Tag(name = "FR-18 Equipment, labour and safety")
public class SafetyIncidentController {

    private final SafetyIncidentService service;

    public SafetyIncidentController(SafetyIncidentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List safety incidents", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<SafetyIncidentResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one safety incident")
    public SafetyIncidentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a safety incident", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public SafetyIncidentResponse create(@Validated(OnCreate.class) @RequestBody SafetyIncidentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a safety incident", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public SafetyIncidentResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody SafetyIncidentRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/investigate")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Start the investigation")
    public SafetyIncidentResponse investigate(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.investigate(id, body);
    }

    @PostMapping("/{id}/require-action")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Corrective action is needed")
    public SafetyIncidentResponse requireAction(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.requireAction(id, body);
    }

    @PostMapping("/{id}/resolve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Mark resolved")
    public SafetyIncidentResponse resolve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.resolve(id, body);
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Close the incident")
    public SafetyIncidentResponse close(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.close(id, body);
    }

    @GetMapping("/{id}/events")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the events of one safety incident")
    public List<SafetyIncidentEventResponse> listEvents(@PathVariable Long id) {
        return service.listEvents(id);
    }

    @PostMapping("/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the events of one safety incident")
    public SafetyIncidentEventResponse addSafetyIncidentEvent(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody SafetyIncidentEventRequest request) {
        return service.addSafetyIncidentEvent(id, request);
    }
}
