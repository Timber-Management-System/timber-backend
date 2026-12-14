package lk.timbertrack.sales.fr41_returns_complaints.api;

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
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteResponse;
import lk.timbertrack.sales.fr41_returns_complaints.service.CreditNoteService;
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
 * FR-41 Returns and complaints: REST endpoints for sales.credit_notes.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/credit-notes")
@Tag(name = "FR-41 Returns and complaints")
public class CreditNoteController {

    private final CreditNoteService service;

    public CreditNoteController(CreditNoteService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List credit notes", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<CreditNoteResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one credit note")
    public CreditNoteResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a credit note", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public CreditNoteResponse create(@Validated(OnCreate.class) @RequestBody CreditNoteRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a credit note", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public CreditNoteResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody CreditNoteRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Send for approval")
    public CreditNoteResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Approve the credit note")
    public CreditNoteResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Void (BR-09: never delete)")
    public CreditNoteResponse voidRecord(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.voidRecord(id, body);
    }
}
