package lk.timbertrack.licence.fr06_quota_tracking.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryInput;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaPermitView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.RecordFellingResponse;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-06 quota tracking (screen S-02.4; frontend docs/api/fr-06-fr-07-proposed-contract.md). No edit, no delete (BR-09). */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/quota")
@Tag(name = "FR-06 Quota tracking")
public class QuotaController {

    private final QuotaService service;

    public QuotaController(QuotaService service) {
        this.service = service;
    }

    @GetMapping("/permits")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Approved permits with allocated, used and remaining m³", description = "q = permit or site; status = ACTIVE|SUSPENDED|EXPIRED.")
    public PageResponse<QuotaPermitView> permits(@ParameterObject PageQuery page, @RequestParam(required = false) String status) {
        return service.permits(page, status);
    }

    @GetMapping("/permits/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "One permit's quota with the split per species")
    public QuotaPermitView permit(@PathVariable Long id) {
        return service.permit(id);
    }

    @GetMapping("/permits/{id}/felling-entries")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "A permit's felling entries, approved and blocked, newest first")
    public PageResponse<FellingEntryView> entries(@PathVariable Long id, @ParameterObject PageQuery page) {
        return service.entries(id, page);
    }

    @GetMapping("/felling-entries")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Felling entries", description = "status = APPROVED|BLOCKED (BLOCKED = attempts refused by BR-01); permitId optional.")
    public PageResponse<FellingEntryView> allEntries(@ParameterObject PageQuery page, @RequestParam(required = false) String status,
            @RequestParam(required = false) Long permitId) {
        return service.allEntries(page, status, permitId);
    }

    @PostMapping("/felling-entries")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Record felling against a permit", description = "Send an Idempotency-Key. 422 QUOTA_EXCEEDED / QUOTA_EXHAUSTED "
            + "(details.availableM3, details.requestedM3; a BLOCKED entry is kept), 409 QUOTA_CHANGED, 422 PERMIT_NOT_ACTIVE, DOCUMENT_EXPIRED, INVALID_INPUT.")
    public RecordFellingResponse record(@Validated @RequestBody FellingEntryInput input) {
        return service.record(input);
    }
}
