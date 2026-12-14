package lk.timbertrack.sales.fr39_invoicing_payments.api;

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
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.service.PaymentService;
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
 * FR-39 Invoicing and payments: REST endpoints for sales.payments.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/payments")
@Tag(name = "FR-39 Invoicing and payments")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List payments", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<PaymentResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one payment")
    public PaymentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a payment", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public PaymentResponse create(@Validated(OnCreate.class) @RequestBody PaymentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a payment", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public PaymentResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody PaymentRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/clear")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Mark the payment cleared by the bank")
    public PaymentResponse clear(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.clear(id, body);
    }

    @PostMapping("/{id}/bounce")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Mark bounced and reverse its allocations")
    public PaymentResponse bounce(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.bounce(id, body);
    }

    @GetMapping("/{id}/allocations")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List the allocations of one payment")
    public List<PaymentAllocationResponse> listAllocations(@PathVariable Long id) {
        return service.listAllocations(id);
    }

    @PostMapping("/{id}/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the allocations of one payment")
    public PaymentAllocationResponse addPaymentAllocation(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PaymentAllocationRequest request) {
        return service.addPaymentAllocation(id, request);
    }
}
