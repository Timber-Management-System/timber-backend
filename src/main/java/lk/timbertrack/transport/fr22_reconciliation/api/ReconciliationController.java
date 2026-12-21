package lk.timbertrack.transport.fr22_reconciliation.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationResponse;
import lk.timbertrack.transport.fr22_reconciliation.service.ReconciliationService;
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
 * FR-22 Trip reconciliation: REST endpoints for the reconciliation records (transport.reconciliations), including BR-07
 * approval of a flagged difference. The arrival and reconciliation page works per trip on
 * /transport/reconciliation/trips ({@link TransportTripController}), which writes these records.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/reconciliation/records")
@Tag(name = "FR-22 Trip reconciliation")
public class ReconciliationController {

    private final ReconciliationService service;

    public ReconciliationController(ReconciliationService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List reconciliations", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ReconciliationResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Get one reconciliation")
    public ReconciliationResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Create a reconciliation", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public ReconciliationResponse create(@Validated(OnCreate.class) @RequestBody ReconciliationRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Update a reconciliation", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public ReconciliationResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody ReconciliationRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.TRANSPORT, action = Action.APPROVE)
    @Operation(summary = "Accept a flagged difference with a reason")
    public ReconciliationResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }
}
