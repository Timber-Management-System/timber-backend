package lk.timbertrack.sales.fr38_dispatch.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr38_dispatch.service.DispatchExtrasService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-38 Dispatch. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-38 Dispatch")
public class DispatchExtrasController {

    private final DispatchExtrasService service;

    public DispatchExtrasController(DispatchExtrasService service) {
        this.service = service;
    }

    @GetMapping("/sales/dispatches/{id}/note")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Printable dispatch note (PDF)")
    public ResponseEntity<byte[]> note(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("dispatch-note-" + id + ".pdf").build().toString())
                .body(service.note(id));
    }
}
