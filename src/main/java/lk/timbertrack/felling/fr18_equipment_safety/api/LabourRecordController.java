package lk.timbertrack.felling.fr18_equipment_safety.api;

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
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.service.LabourRecordService;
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
 * FR-18 Equipment, labour and safety: REST endpoints for felling.labour_records.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling/labour-records")
@Tag(name = "FR-18 Equipment, labour and safety")
public class LabourRecordController {

    private final LabourRecordService service;

    public LabourRecordController(LabourRecordService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List labour records", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<LabourRecordResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one labour record")
    public LabourRecordResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a labour record", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public LabourRecordResponse create(@Validated(OnCreate.class) @RequestBody LabourRecordRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a labour record", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public LabourRecordResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody LabourRecordRequest request) {
        return service.update(id, request);
    }

    // ---- approval workflow: DRAFT -> SUBMITTED -> APPROVED, SUBMITTED -> DRAFT (returned), DRAFT | SUBMITTED -> VOID ----

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Send a draft labour record for approval")
    public LabourRecordResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Approve a submitted labour record", description = "BR-07: not by the person who entered it or last changed it (403 SELF_APPROVAL_NOT_ALLOWED).")
    public LabourRecordResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/return")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Return a submitted labour record for correction", description = "reason = what to correct. BR-07 as for approve.")
    public LabourRecordResponse returnForCorrection(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.returnForCorrection(id, body);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Void a draft or submitted labour record", description = "reason is required. The record stays (BR-09).")
    public LabourRecordResponse voidRecord(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.voidRecord(id, body);
    }
}
