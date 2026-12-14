package lk.timbertrack.licence.fr09_permit_documents.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.licence.fr09_permit_documents.service.PermitDocumentsExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-09 Permit documents: report, search, print and workflow endpoints (see PermitDocumentsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-09 Permit documents")
public class PermitDocumentsExtrasController {

    private final PermitDocumentsExtrasService service;

    public PermitDocumentsExtrasController(PermitDocumentsExtrasService service) {
        this.service = service;
    }

    @GetMapping("/licence-permit/permit-documents/readiness")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Per permit: which required documents are present, missing or expired (COMPLIANT / PENDING / MISSING / EXPIRED)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-09 is done.")
    public JsonNode readiness(@RequestParam Map<String, String> params) {
        return service.readiness(params);
    }
}
