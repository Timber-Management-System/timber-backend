package lk.timbertrack.licence.fr08_transport_permit.api;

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
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogResponse;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitResponse;
import lk.timbertrack.licence.fr08_transport_permit.service.TransportPermitService;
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
 * FR-08 Transport permit: REST endpoints for licence.transport_permits.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/transport-permits")
@Tag(name = "FR-08 Transport permit")
public class TransportPermitController {

    private final TransportPermitService service;

    public TransportPermitController(TransportPermitService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List transport permits", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<TransportPermitResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one transport permit")
    public TransportPermitResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Create a transport permit", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public TransportPermitResponse create(@Validated(OnCreate.class) @RequestBody TransportPermitRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Update a transport permit", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public TransportPermitResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody TransportPermitRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Send for approval")
    public TransportPermitResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Approve")
    public TransportPermitResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reject with a reason")
    public TransportPermitResponse reject(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reject(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Cancel the permit")
    public TransportPermitResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/logs")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List the logs of one transport permit")
    public List<TransportPermitLogResponse> listLogs(@PathVariable Long id) {
        return service.listLogs(id);
    }

    @PostMapping("/{id}/logs")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the logs of one transport permit")
    public TransportPermitLogResponse addTransportPermitLog(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody TransportPermitLogRequest request) {
        return service.addTransportPermitLog(id, request);
    }
}
