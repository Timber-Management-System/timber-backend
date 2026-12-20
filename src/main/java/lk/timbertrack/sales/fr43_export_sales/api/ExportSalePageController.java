package lk.timbertrack.sales.fr43_export_sales.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportPageRequests;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleInput;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleView;
import lk.timbertrack.sales.fr43_export_sales.service.ExportSalePageService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-43 Export sales as the page uses them. Every change answers with the whole order and its document checklist.
 * Sales records and edits; the approver verifies documents, sends back for revision, releases (BR-12, BR-07) or
 * rejects; Transport dispatches. Controllers only translate HTTP to service calls.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/export-sales")
@Tag(name = "FR-43 Export sales")
public class ExportSalePageController {

    private final ExportSalePageService service;

    public ExportSalePageController(ExportSalePageService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List export sales", description = "Latest change first. q=reference, customer, destination or container; status.")
    public PageResponse<ExportSaleView> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "One export sale")
    public ExportSaleView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Record an export sale", description = "draft=true saves a DRAFT; false submits it (PENDING_DOCS): 422 INCOMPLETE "
            + "(details.field) when the destination, currency, value or ETD is missing.")
    public ExportSaleView create(@Validated @RequestBody ExportSaleInput body) {
        return service.create(body);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Save changes", description = "409 NOT_EDITABLE; during a revision 409 FIELD_LOCKED (details.fields).")
    public ExportSaleView update(@PathVariable Long id, @Validated @RequestBody ExportSaleInput body) {
        return service.update(id, body);
    }

    @PostMapping("/{id}/stage")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Submit a draft or take it back to draft")
    public ExportSaleView stage(@PathVariable Long id, @Validated @RequestBody ExportPageRequests.Stage body) {
        return service.stage(id, body);
    }

    @PostMapping("/{id}/documents/{docType}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Upload or replace a document", description = "During a revision only the listed documents: 409 DOCUMENT_LOCKED.")
    public ExportSaleView upload(@PathVariable Long id, @PathVariable String docType, @Validated @RequestBody ExportPageRequests.Upload body) {
        return service.upload(id, docType, body);
    }

    @PostMapping(path = "/{id}/documents/{docType}/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Upload or replace a document with its file", description = "multipart: file (PDF, PNG, JPEG or WEBP) and number. "
            + "422 FILE_TYPE_NOT_ALLOWED, 413 FILE_TOO_LARGE; during a revision only the listed documents (409 DOCUMENT_LOCKED).")
    public ExportSaleView uploadFile(@PathVariable Long id, @PathVariable String docType, @RequestPart("file") MultipartFile file,
            @RequestParam("number") String number) throws IOException {
        return service.uploadFile(id, docType, number, file);
    }

    @GetMapping("/{id}/documents/{docType}/file")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "The stored file of a document", description = "Shown inline for the preview. 409 DOCUMENT_NOT_UPLOADED.")
    public ResponseEntity<Resource> file(@PathVariable Long id, @PathVariable String docType) {
        ExportSalePageService.DocumentFile file = service.documentFile(id, docType);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(file.fileName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file.path()));
    }

    @PostMapping("/{id}/documents/{docType}/remove")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Remove an uploaded document")
    public ExportSaleView removeDocument(@PathVariable Long id, @PathVariable String docType) {
        return service.removeDocument(id, docType);
    }

    @PostMapping("/{id}/documents/{docType}/verify")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Verify a document", description = "VERIFIED, DEFECTIVE (needs defectNote) or back to UNVERIFIED.")
    public ExportSaleView verify(@PathVariable Long id, @PathVariable String docType, @Validated @RequestBody ExportPageRequests.Verify body) {
        return service.verify(id, docType, body);
    }

    @PostMapping("/{id}/request-revision")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Send back for a targeted revision")
    public ExportSaleView requestRevision(@PathVariable Long id, @Validated @RequestBody ExportPageRequests.Revision body) {
        return service.requestRevision(id, body);
    }

    @PostMapping("/{id}/resubmit-revision")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Resubmit after the revision", description = "409 REVISION_DOCS_PENDING (details.docTypes).")
    public ExportSaleView resubmit(@PathVariable Long id) {
        return service.resubmit(id);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Release for dispatch", description = "BR-12 every required document VERIFIED (EXPORT_DOCS_INCOMPLETE), none "
            + "DEFECTIVE; BR-07 not by the person who recorded the order (SELF_APPROVAL_NOT_ALLOWED).")
    public ExportSaleView approve(@PathVariable Long id, @Validated @RequestBody(required = false) ExportPageRequests.Decision body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Reject (cancel) with a reason")
    public ExportSaleView reject(@PathVariable Long id, @Validated @RequestBody(required = false) ExportPageRequests.Decision body) {
        return service.reject(id, body);
    }

    @PostMapping("/{id}/dispatch")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Mark dispatched (Transport)", description = "Needs TRANSPORT:UPDATE, as the page offers it to Transport. DOCS_READY "
            + "only; BR-12 again; 422 DISPATCH_BEFORE_ORDER.")
    public ExportSaleView dispatch(@PathVariable Long id, @Validated @RequestBody ExportPageRequests.Dispatch body) {
        return service.dispatch(id, body);
    }
}
