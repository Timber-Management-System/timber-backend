package lk.timbertrack.reporting.fr50_permit_utilization.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.fr50_permit_utilization.service.PermitUtilizationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-50 Permit utilisation and expiry report. */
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
    @Operation(summary = "Quota allowed vs used per permit, the outlook to expiry, and expiring documents",
            description = "format=json (default) returns permits, entries, documents and rows; format=csv or pdf downloads the report.")
    public ResponseEntity<?> report(@RequestParam Map<String, String> params) {
        ReportExport.Format format = ReportExport.format(params);
        return format == ReportExport.Format.JSON ? ResponseEntity.ok(service.report()) : service.file(format);
    }
}
