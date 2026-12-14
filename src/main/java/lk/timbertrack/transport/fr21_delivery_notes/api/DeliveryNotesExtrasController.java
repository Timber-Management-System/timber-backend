package lk.timbertrack.transport.fr21_delivery_notes.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.transport.fr21_delivery_notes.service.DeliveryNotesExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-21 Delivery notes: report, search, print and workflow endpoints (see DeliveryNotesExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-21 Delivery notes")
public class DeliveryNotesExtrasController {

    private final DeliveryNotesExtrasService service;

    public DeliveryNotesExtrasController(DeliveryNotesExtrasService service) {
        this.service = service;
    }

    @GetMapping("/transport/delivery-notes/{id}/pdf")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Printable delivery note (PDF, OpenPDF)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-21 is done.")
    public JsonNode pdf(@PathVariable Long id, @RequestParam Map<String, String> params) {
        return service.pdf(id, params);
    }
}
