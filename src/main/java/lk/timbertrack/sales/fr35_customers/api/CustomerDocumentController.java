package lk.timbertrack.sales.fr35_customers.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr35_customers.api.dto.CustomerDocumentResponse;
import lk.timbertrack.sales.fr35_customers.domain.CustomerDocument;
import lk.timbertrack.sales.fr35_customers.service.CustomerDocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ApiPaths.V1 + "/sales/customers/{customerId}/documents")
@Tag(name = "FR-35 Customer Documents")
public class CustomerDocumentController {

    private final CustomerDocumentService documentService;

    public CustomerDocumentController(CustomerDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List customer documents")
    public List<CustomerDocumentResponse> list(@PathVariable Long customerId) {
        return documentService.listDocuments(customerId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Upload a customer document")
    public ResponseEntity<CustomerDocumentResponse> upload(
            @PathVariable Long customerId,
            @RequestParam("file") MultipartFile file,
            Principal principal) {
        String uploader = principal != null ? principal.getName() : "Staff";
        CustomerDocumentResponse created = documentService.uploadDocument(customerId, file, uploader);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{documentId}/download")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Download or preview a customer document")
    public ResponseEntity<byte[]> download(
            @PathVariable Long customerId,
            @PathVariable Long documentId,
            @RequestParam(defaultValue = "false") boolean inline) {
        CustomerDocument doc = documentService.getDocumentEntity(customerId, documentId);

        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(doc.getFileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(doc.getFileData());
    }

    @PostMapping("/{documentId}/delete")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Delete a customer document")
    public ResponseEntity<?> deleteViaPost(
            @PathVariable Long customerId,
            @PathVariable Long documentId) {
        try {
            documentService.deleteDocument(customerId, documentId);
            return ResponseEntity.ok(Map.of("deleted", true, "id", documentId));
        } catch (Exception ex) {
            ex.printStackTrace();
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "message", root.getClass().getSimpleName() + ": " + String.valueOf(root.getMessage())
                    ));
        }
    }

    @DeleteMapping("/{documentId}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Delete a customer document via DELETE")
    public ResponseEntity<?> delete(
            @PathVariable Long customerId,
            @PathVariable Long documentId) {
        try {
            documentService.deleteDocument(customerId, documentId);
            return ResponseEntity.ok(Map.of("deleted", true, "id", documentId));
        } catch (Exception ex) {
            ex.printStackTrace();
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "message", root.getClass().getSimpleName() + ": " + String.valueOf(root.getMessage())
                    ));
        }
    }
}
