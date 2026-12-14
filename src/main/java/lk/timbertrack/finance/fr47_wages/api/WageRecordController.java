package lk.timbertrack.finance.fr47_wages.api;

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
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentResponse;
import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordResponse;
import lk.timbertrack.finance.fr47_wages.service.WageRecordService;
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
 * FR-47 Wages: REST endpoints for finance.wage_records.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/wages")
@Tag(name = "FR-47 Wages")
public class WageRecordController {

    private final WageRecordService service;

    public WageRecordController(WageRecordService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List wage records", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<WageRecordResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one wage record")
    public WageRecordResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a wage record", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public WageRecordResponse create(@Validated(OnCreate.class) @RequestBody WageRecordRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a wage record", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public WageRecordResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody WageRecordRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Submit the week for approval")
    public WageRecordResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Approve wages")
    public WageRecordResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/pay")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Mark paid (set paid_on)")
    public WageRecordResponse pay(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.pay(id, body);
    }

    @GetMapping("/{id}/adjustments")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List the adjustments of one wage record")
    public List<WageAdjustmentResponse> listAdjustments(@PathVariable Long id) {
        return service.listAdjustments(id);
    }

    @PostMapping("/{id}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the adjustments of one wage record")
    public WageAdjustmentResponse addWageAdjustment(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody WageAdjustmentRequest request) {
        return service.addWageAdjustment(id, request);
    }
}
