package lk.timbertrack.sawmill.fr27_machine_usage.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.service.MachineDowntimeService;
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
 * FR-27 Machine usage: REST endpoints for sawmill.machine_downtime.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/machine-usage/downtime")
@Tag(name = "FR-27 Machine usage")
public class MachineDowntimeController {

    private final MachineDowntimeService service;

    public MachineDowntimeController(MachineDowntimeService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List machine downtime", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<MachineDowntimeResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Get one machine downtime")
    public MachineDowntimeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Create a machine downtime", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public MachineDowntimeResponse create(@Validated(OnCreate.class) @RequestBody MachineDowntimeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Update a machine downtime", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public MachineDowntimeResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody MachineDowntimeRequest request) {
        return service.update(id, request);
    }
}
