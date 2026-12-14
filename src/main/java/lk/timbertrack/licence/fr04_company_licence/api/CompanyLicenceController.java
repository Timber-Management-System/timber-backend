package lk.timbertrack.licence.fr04_company_licence.api;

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
import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentResponse;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService;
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
 * FR-04 Company licence: REST endpoints for licence.company_licences.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/licences")
@Tag(name = "FR-04 Company licence")
public class CompanyLicenceController {

    private final CompanyLicenceService service;

    public CompanyLicenceController(CompanyLicenceService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List company licences", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<CompanyLicenceResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one company licence")
    public CompanyLicenceResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Create a company licence", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public CompanyLicenceResponse create(@Validated(OnCreate.class) @RequestBody CompanyLicenceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Update a company licence", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public CompanyLicenceResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody CompanyLicenceRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/suspend")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Suspend a licence")
    public CompanyLicenceResponse suspend(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.suspend(id, body);
    }

    @PostMapping("/{id}/reinstate")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reinstate a suspended licence")
    public CompanyLicenceResponse reinstate(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reinstate(id, body);
    }

    @GetMapping("/{id}/documents")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List the documents of one company licence")
    public List<LicenceDocumentResponse> listDocuments(@PathVariable Long id) {
        return service.listDocuments(id);
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the documents of one company licence")
    public LicenceDocumentResponse addLicenceDocument(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody LicenceDocumentRequest request) {
        return service.addLicenceDocument(id, request);
    }
}
