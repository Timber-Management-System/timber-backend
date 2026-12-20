package lk.timbertrack.finance.fr47_wages.api;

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
import lk.timbertrack.finance.fr47_wages.api.dto.WorkerRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WorkerResponse;
import lk.timbertrack.finance.fr47_wages.service.WageAccess;
import lk.timbertrack.finance.fr47_wages.service.WorkerService;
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
 * FR-47 Wages: REST endpoints for finance.workers.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/workers")
@Tag(name = "FR-47 Wages")
public class WorkerController {

    private final WorkerService service;

    public WorkerController(WorkerService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List workers", description = "Wage readers only (finance or Auditor). 1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<WorkerResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        WageAccess.requireReader();
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one worker", description = "Wage readers only (finance or Auditor).")
    public WorkerResponse get(@PathVariable Long id) {
        WageAccess.requireReader();
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a worker", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public WorkerResponse create(@Validated(OnCreate.class) @RequestBody WorkerRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a worker", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public WorkerResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody WorkerRequest request) {
        return service.update(id, request);
    }
}
