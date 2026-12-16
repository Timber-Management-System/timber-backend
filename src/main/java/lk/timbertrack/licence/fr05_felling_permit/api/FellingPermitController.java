package lk.timbertrack.licence.fr05_felling_permit.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.AmendQuotaRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitFormOptions;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitInput;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitReasonRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSummaryResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitView;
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

/** FR-05 felling permits (screens S-02.1, S-02.3, S-18.3; sequence diagram B). No delete (BR-09). */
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
    @Operation(summary = "List felling permits", description = "q = permit, licence or site; status = DRAFT|PENDING|ACTIVE|SUSPENDED|EXPIRED|REJECTED|expiring.")
    public PageResponse<PermitView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String status) {
        return service.list(page, status);
    }

    @GetMapping("/summary")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Counts for the register cards")
    public PermitSummaryResponse summary() {
        return service.summary();
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Licences, authorities, sites with lots, species and the volume method for the permit form")
    public PermitFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one felling permit with its quota split and amendments")
    public PermitView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Record a felling permit", description = "draft = true saves a DRAFT; otherwise it is checked (BR-02, BR-06) and sent for approval (PENDING).")
    public PermitView create(@Validated @RequestBody PermitInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Edit a DRAFT or PENDING permit", description = "409 NOT_EDITABLE once it is decided.")
    public PermitView update(@PathVariable Long id, @Validated @RequestBody PermitInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Approve a pending permit (BR-07: not by the person who recorded it)")
    public PermitView approve(@PathVariable Long id, @Validated @RequestBody(required = false) PermitReasonRequest body) {
        return service.approve(id, body == null ? null : body.reason());
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reject a pending permit with a reason")
    public PermitView reject(@PathVariable Long id, @Validated @RequestBody PermitReasonRequest body) {
        return service.reject(id, body.reason());
    }

    @PostMapping("/{id}/suspend")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Suspend an active permit with a reason (felling is blocked)")
    public PermitView suspend(@PathVariable Long id, @Validated @RequestBody PermitReasonRequest body) {
        return service.suspend(id, body.reason());
    }

    @PostMapping("/{id}/reinstate")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reinstate a suspended permit with a reason")
    public PermitView reinstate(@PathVariable Long id, @Validated @RequestBody PermitReasonRequest body) {
        return service.reinstate(id, body.reason());
    }

    @PostMapping("/{id}/amendments")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Amend the quota", description = "Never below what is already felled (422 QUOTA_BELOW_USED); the change is kept (BR-09).")
    public PermitView amend(@PathVariable Long id, @Validated @RequestBody AmendQuotaRequest input) {
        return service.amend(id, input);
    }
}
