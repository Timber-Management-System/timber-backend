package lk.timbertrack.licence.fr09_permit_documents.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.ComplianceReportRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.DocumentDecisionRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.LegalHoldRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.LinkablePermitView;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentView;
import lk.timbertrack.licence.fr09_permit_documents.service.PermitDocumentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** FR-09 permit documents and compliance reports (screens S-02.7, S-18.5). No delete (BR-09). */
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
    @Operation(summary = "Documents and reports, newest first", description = "q, category, status, format, linkedRef.")
    public PageResponse<PermitDocumentView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String category,
            @RequestParam(required = false) String status, @RequestParam(required = false) String format,
            @RequestParam(required = false) String linkedRef) {
        return service.list(page, category, status, format, linkedRef);
    }

    @GetMapping("/linkable-permits")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Licences and permits a document can be linked to, with BR-06 expiry")
    public List<LinkablePermitView> linkablePermits() {
        return service.linkablePermits();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "One document with its audit trail")
    public PermitDocumentView get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/file")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Download the file (a compliance report download is logged)")
    public ResponseEntity<Resource> file(@PathVariable Long id) {
        PermitDocumentService.FileDownload file = service.file(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.meta().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.meta().originalName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file.path()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Upload a scan", description = "409 BR06_PERMIT_EXPIRED, 400 INVALID_FILE, 422 CHECKSUM_MISMATCH, 409 NOT_REPLACEABLE; replacesId uploads the next revision.")
    public PermitDocumentView upload(@RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String linkedRef,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) Long replacesId,
            @RequestParam(required = false) String checksumSha256) {
        return service.upload(file, category, linkedRef, title, note, replacesId, checksumSha256);
    }

    @PostMapping("/{id}/verify")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Verify a pending document (BR-07: not the uploader)")
    public PermitDocumentView verify(@PathVariable Long id, @Validated @RequestBody(required = false) DocumentDecisionRequest body) {
        return service.decide(id, true, body == null ? null : body.reason(), body == null ? null : body.version());
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Reject a pending document with a reason (it is kept)")
    public PermitDocumentView reject(@PathVariable Long id, @Validated @RequestBody DocumentDecisionRequest body) {
        return service.decide(id, false, body.reason(), body.version());
    }

    @PostMapping("/{id}/legal-hold")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
    @Operation(summary = "Place or release a legal hold with a reason")
    public PermitDocumentView legalHold(@PathVariable Long id, @Validated @RequestBody LegalHoldRequest body) {
        return service.legalHold(id, body.active(), body.reason(), body.version());
    }

    @PostMapping("/compliance-reports")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.CREATE)
    @Operation(summary = "Generate a compliance report PDF from the verified documents of a period")
    public PermitDocumentView generateReport(@Validated @RequestBody ComplianceReportRequest body) {
        return service.generateReport(body);
    }
}
