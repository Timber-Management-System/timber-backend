package lk.timbertrack.licence.fr09_permit_documents.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentResponse;
import lk.timbertrack.licence.fr09_permit_documents.service.PermitDocumentService;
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
 * FR-09 Permit documents: REST endpoints for licence.permit_documents.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/permit-documents")
@Tag(name = "FR-09 Permit documents")
public class PermitDocumentController {

    private final PermitDocumentService service;

    public PermitDocumentController(PermitDocumentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List permit documents", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<PermitDocumentResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one permit document")
    public PermitDocumentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Create a permit document", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public PermitDocumentResponse create(@Validated(OnCreate.class) @RequestBody PermitDocumentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Update a permit document", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public PermitDocumentResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody PermitDocumentRequest request) {
        return service.update(id, request);
    }
}
