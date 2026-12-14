package lk.timbertrack.reporting.fr54_traceability_audit.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr54_traceability_audit.service.TraceabilityAuditService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-54 Traceability audit report: report, search, print and workflow endpoints (see TraceabilityAuditService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-54 Traceability audit report")
public class TraceabilityAuditController {

    private final TraceabilityAuditService service;

    public TraceabilityAuditController(TraceabilityAuditService service) {
        this.service = service;
    }

    @GetMapping("/reports/traceability")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Permit-to-sale reconciliation for auditors: OVER_QUOTA, INVESTIGATION, IN_TRANSIT, RECONCILED", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-54 is done.")
    public JsonNode report(@RequestParam Map<String, String> params) {
        return service.report(params);
    }
}
