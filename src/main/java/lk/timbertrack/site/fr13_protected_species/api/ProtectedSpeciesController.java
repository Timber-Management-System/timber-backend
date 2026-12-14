package lk.timbertrack.site.fr13_protected_species.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventResponse;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesResponse;
import lk.timbertrack.site.fr13_protected_species.service.ProtectedSpeciesService;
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
 * FR-13 Protected species: REST endpoints for site.protected_species.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/protected-species")
@Tag(name = "FR-13 Protected species")
public class ProtectedSpeciesController {

    private final ProtectedSpeciesService service;

    public ProtectedSpeciesController(ProtectedSpeciesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List protected species", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ProtectedSpeciesResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one protected specy")
    public ProtectedSpeciesResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a protected specy", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public ProtectedSpeciesResponse create(@Validated(OnCreate.class) @RequestBody ProtectedSpeciesRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a protected specy", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public ProtectedSpeciesResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody ProtectedSpeciesRequest request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/events")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the events of one protected specy")
    public List<ProtectedSpeciesEventResponse> listEvents(@PathVariable Long id) {
        return service.listEvents(id);
    }

    @PostMapping("/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the events of one protected specy")
    public ProtectedSpeciesEventResponse addProtectedSpeciesEvent(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody ProtectedSpeciesEventRequest request) {
        return service.addProtectedSpeciesEvent(id, request);
    }
}
