package lk.timbertrack.licence.fr08_transport_permit.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportAdjustmentRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportFormOptions;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitInput;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitView;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportReasonRequest;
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

/** FR-08 transport permits (screen S-02.6). No delete (BR-09). */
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
    @Operation(summary = "List transport permits", description = "q = permit, felling permit, delivery note, vehicle or driver; status; scope; parent = felling permit number.")
    public PageResponse<TransportPermitView> list(@ParameterObject PageQuery page,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String parent,
            @RequestParam(required = false) String scope) {
        return service.list(page, status, parent, scope);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Active felling permits with quota left, and the QR-tagged logs still at the site")
    public TransportFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "One transport permit with its logs and audit trail")
    public TransportPermitView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Record a transport permit", description = "draft = true saves a DRAFT; otherwise PENDING, or ACTIVE with issueImmediately "
            + "(needs APPROVE). 409 PERMIT_ID_EXISTS, 422 LOG_NOT_AVAILABLE, 422 PERMIT_NOT_VALID (BR-06).")
    public TransportPermitView create(@Validated @RequestBody TransportPermitInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Edit a DRAFT or PENDING permit (409 NOT_EDITABLE otherwise)")
    public TransportPermitView update(@PathVariable Long id, @Validated @RequestBody TransportPermitInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Approve a pending permit (BR-07: not by the person who recorded it)")
    public TransportPermitView approve(@PathVariable Long id, @Validated @RequestBody(required = false) TransportReasonRequest body) {
        return service.approve(id, body == null ? null : body.reason(), body == null ? null : body.version());
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reject a pending permit with a reason")
    public TransportPermitView reject(@PathVariable Long id, @Validated @RequestBody TransportReasonRequest body) {
        return service.reject(id, body.reason(), body.version());
    }

    @PostMapping("/{id}/dispatch")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Dispatch the next trip (409 NOT_DISPATCHABLE when none is left; BR-06 after the last day)")
    public TransportPermitView dispatch(@PathVariable Long id, @Validated @RequestBody(required = false) TransportReasonRequest body) {
        return service.dispatch(id, body == null ? null : body.version());
    }

    @PostMapping("/{id}/adjustments")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Log a BR-09 adjustment with a reason, optionally correcting the volume")
    public TransportPermitView adjust(@PathVariable Long id, @Validated @RequestBody TransportAdjustmentRequest body) {
        return service.adjust(id, body);
    }
}
