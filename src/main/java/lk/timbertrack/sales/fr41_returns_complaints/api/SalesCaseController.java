package lk.timbertrack.sales.fr41_returns_complaints.api;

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
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseResponse;
import lk.timbertrack.sales.fr41_returns_complaints.service.SalesCaseService;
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
 * FR-41 Returns and complaints: REST endpoints for sales.cases.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/cases")
@Tag(name = "FR-41 Returns and complaints")
public class SalesCaseController {

    private final SalesCaseService service;

    public SalesCaseController(SalesCaseService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List cases", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<SalesCaseResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one case")
    public SalesCaseResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a case", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public SalesCaseResponse create(@Validated(OnCreate.class) @RequestBody SalesCaseRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a case", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public SalesCaseResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody SalesCaseRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/inspect")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Start the inspection")
    public SalesCaseResponse inspect(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.inspect(id, body);
    }

    @PostMapping("/{id}/propose")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Propose a resolution")
    public SalesCaseResponse propose(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.propose(id, body);
    }

    @PostMapping("/{id}/resolve")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Approve the resolution (credit note / replacement)")
    public SalesCaseResponse resolve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.resolve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Reject the claim")
    public SalesCaseResponse reject(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reject(id, body);
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Close the case")
    public SalesCaseResponse close(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.close(id, body);
    }

    @GetMapping("/{id}/items")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the items of one case")
    public List<CaseItemResponse> listItems(@PathVariable Long id) {
        return service.listItems(id);
    }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the items of one case")
    public CaseItemResponse addCaseItem(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody CaseItemRequest request) {
        return service.addCaseItem(id, request);
    }

    @GetMapping("/{id}/inspections")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the inspections of one case")
    public List<CaseInspectionResponse> listInspections(@PathVariable Long id) {
        return service.listInspections(id);
    }

    @PostMapping("/{id}/inspections")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the inspections of one case")
    public CaseInspectionResponse addCaseInspection(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody CaseInspectionRequest request) {
        return service.addCaseInspection(id, request);
    }

    @GetMapping("/{id}/resolutions")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the resolutions of one case")
    public List<CaseResolutionResponse> listResolutions(@PathVariable Long id) {
        return service.listResolutions(id);
    }

    @PostMapping("/{id}/resolutions")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the resolutions of one case")
    public CaseResolutionResponse addCaseResolution(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody CaseResolutionRequest request) {
        return service.addCaseResolution(id, request);
    }

    @GetMapping("/{id}/messages")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the messages of one case")
    public List<CaseMessageResponse> listMessages(@PathVariable Long id) {
        return service.listMessages(id);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the messages of one case")
    public CaseMessageResponse addCaseMessage(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody CaseMessageRequest request) {
        return service.addCaseMessage(id, request);
    }
}
