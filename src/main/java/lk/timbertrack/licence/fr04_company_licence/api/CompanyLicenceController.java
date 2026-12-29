package lk.timbertrack.licence.fr04_company_licence.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceInput;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceSummaryResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceView;
import lk.timbertrack.licence.fr04_company_licence.api.dto.RenewRequest;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** FR-04 company licences (screens S-02.1, S-02.2; SDD 10.4). No delete (BR-09). */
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
    @Operation(summary = "Company licences, soonest expiry first",
            description = "Filters: q, type, status = active | expiring-soon | expired (Colombo days). 1-based paging.")
    public PageResponse<LicenceView> list(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String q, @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        return service.list(new PageQuery(page, pageSize, null, q), type, status);
    }

    @GetMapping("/summary")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Total, active, expiring soon and expired (FR-04.1)")
    public LicenceSummaryResponse summary() {
        return service.summary();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "One licence with its documents and history")
    public LicenceView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Register a licence", description = "409 DUPLICATE_LICENCE; the expiry must be after the issue date.")
    public LicenceView create(@Validated @RequestBody LicenceInput body) {
        return service.create(body);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Correct a licence with a reason (FR-04.3)", description = "422 NO_CHANGES when nothing changed.")
    public LicenceView correct(@PathVariable Long id, @Validated @RequestBody LicenceInput body) {
        return service.correct(id, body);
    }

    @PostMapping("/{id}/renew")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Renew: a new period that ends later (FR-04.4)", description = "422 RENEWAL_NOT_LATER.")
    public LicenceView renew(@PathVariable Long id, @Validated @RequestBody RenewRequest body) {
        return service.renew(id, body);
    }

    @GetMapping("/{id}/documents")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "The licence's documents")
    public List<LicenceView.Document> documents(@PathVariable Long id) {
        return service.documents(id);
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Upload a licence document (PDF, JPEG or PNG, max 5 MB; FR-04.5)")
    public LicenceView upload(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return service.addDocument(id, file);
    }
}
