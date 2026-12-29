package lk.timbertrack.transport.fr21_delivery_notes.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.transport.fr21_delivery_notes.service.DeliveryNotesExtrasService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-21 Delivery notes")
public class DeliveryNotesExtrasController {

    private final DeliveryNotesExtrasService service;

    public DeliveryNotesExtrasController(DeliveryNotesExtrasService service) {
        this.service = service;
    }

    @GetMapping("/transport/delivery-notes/{noteNo}/pdf")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Printable delivery note (PDF), by note number or id")
    public ResponseEntity<byte[]> pdf(@PathVariable String noteNo) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"delivery-note.pdf\"")
                .body(service.pdf(noteNo));
    }
}
