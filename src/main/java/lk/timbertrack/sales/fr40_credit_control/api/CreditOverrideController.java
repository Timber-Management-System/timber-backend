package lk.timbertrack.sales.fr40_credit_control.api;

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
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideResponse;
import lk.timbertrack.sales.fr40_credit_control.service.CreditOverrideService;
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
 * FR-40 Credit control: REST endpoints for sales.credit_overrides.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/credit-control/overrides")
@Tag(name = "FR-40 Credit control")
public class CreditOverrideController {

    private final CreditOverrideService service;

    public CreditOverrideController(CreditOverrideService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List credit overrides", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<CreditOverrideResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one credit override")
    public CreditOverrideResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a credit override", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public CreditOverrideResponse create(@Validated(OnCreate.class) @RequestBody CreditOverrideRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a credit override", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public CreditOverrideResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody CreditOverrideRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Allow one order over the credit limit")
    public CreditOverrideResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Reject the override")
    public CreditOverrideResponse reject(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reject(id, body);
    }
}
