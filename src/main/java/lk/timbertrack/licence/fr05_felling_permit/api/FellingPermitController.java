package lk.timbertrack.licence.fr05_felling_permit.api;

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
import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaResponse;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService;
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
 * FR-05 Felling permit: REST endpoints for licence.felling_permits.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/felling-permits")
@Tag(name = "FR-05 Felling permit")
public class FellingPermitController {

    private final FellingPermitService service;

    public FellingPermitController(FellingPermitService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List felling permits", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<FellingPermitResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one felling permit")
    public FellingPermitResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Create a felling permit", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public FellingPermitResponse create(@Validated(OnCreate.class) @RequestBody FellingPermitRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Update a felling permit", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public FellingPermitResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody FellingPermitRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Send the permit for approval")
    public FellingPermitResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Approve the permit")
    public FellingPermitResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reject the permit with a reason")
    public FellingPermitResponse reject(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reject(id, body);
    }

    @PostMapping("/{id}/suspend")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Suspend an active permit (store the reason in suspend_reason)")
    public FellingPermitResponse suspend(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.suspend(id, body);
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Close the permit when felling is finished")
    public FellingPermitResponse close(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.close(id, body);
    }

    @GetMapping("/{id}/lots")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List the lots of one felling permit")
    public List<PermitLotResponse> listLots(@PathVariable Long id) {
        return service.listLots(id);
    }

    @PostMapping("/{id}/lots")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lots of one felling permit")
    public PermitLotResponse addPermitLot(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PermitLotRequest request) {
        return service.addPermitLot(id, request);
    }

    @GetMapping("/{id}/species-quotas")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List the species-quotas of one felling permit")
    public List<PermitSpeciesQuotaResponse> listSpeciesQuotas(@PathVariable Long id) {
        return service.listSpeciesQuotas(id);
    }

    @PostMapping("/{id}/species-quotas")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the species-quotas of one felling permit")
    public PermitSpeciesQuotaResponse addPermitSpeciesQuota(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PermitSpeciesQuotaRequest request) {
        return service.addPermitSpeciesQuota(id, request);
    }

    @GetMapping("/{id}/amendments")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List the amendments of one felling permit")
    public List<PermitAmendmentResponse> listAmendments(@PathVariable Long id) {
        return service.listAmendments(id);
    }

    @PostMapping("/{id}/amendments")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the amendments of one felling permit")
    public PermitAmendmentResponse addPermitAmendment(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PermitAmendmentRequest request) {
        return service.addPermitAmendment(id, request);
    }
}
