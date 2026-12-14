package lk.timbertrack.reporting.fr50_permit_utilization.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr50_permit_utilization.service.PermitUtilizationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-50 Permit utilisation report: report, search, print and workflow endpoints (see PermitUtilizationService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-50 Permit utilisation report")
public class PermitUtilizationController {

    private final PermitUtilizationService service;

    public PermitUtilizationController(PermitUtilizationService service) {
        this.service = service;
    }

    @GetMapping("/reports/permit-utilization")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Quota allowed vs", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-50 is done.")
    public JsonNode report(@RequestParam Map<String, String> params) {
        return service.report(params);
    }
}
