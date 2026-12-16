package lk.timbertrack.reporting.fr54_traceability_audit.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.SharedLinkInput;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.SharedLinkView;
import lk.timbertrack.reporting.fr54_traceability_audit.service.SharedLinkService;
import lk.timbertrack.reporting.fr54_traceability_audit.service.TraceabilityAuditService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-54 Traceability and audit: the trace graph, the permit-to-sale reconciliation and read-only shares. */
@RestController
@RequestMapping(ApiPaths.V1 + "/reports/traceability")
@Tag(name = "FR-54 Traceability audit")
public class TraceabilityAuditController {

    private final TraceabilityAuditService service;
    private final SharedLinkService links;

    public TraceabilityAuditController(TraceabilityAuditService service, SharedLinkService links) {
        this.service = service;
        this.links = links;
    }

    @GetMapping
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Trace graph (permit → tree → log → order → batch → invoice → customer) and reconciliation",
            description = "format=json (default) returns nodes, tolerancePercent and rows; format=csv or pdf downloads the reconciliation.")
    public ResponseEntity<?> report(@RequestParam Map<String, String> params) {
        ReportExport.Format format = ReportExport.format(params);
        return format == ReportExport.Format.JSON ? ResponseEntity.ok(service.data()) : service.file(format);
    }

    @GetMapping("/shared-links")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Shares of the traceability record, newest first (permit or sales approvers)")
    public List<SharedLinkView> links() {
        return links.list();
    }

    @PostMapping("/shared-links")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Share the record read-only with a regulator or external auditor (S-19.9)",
            description = "422 INVALID_RECIPIENT, INVALID_EXPIRY (after today, at most 30 days) or INVALID_SCOPE (ALL or a permit number).")
    public SharedLinkView share(@RequestBody SharedLinkInput in) {
        return links.create(in);
    }

    @PostMapping("/shared-links/{id}/revoke")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Revoke a share now", description = "409 ALREADY_REVOKED.")
    public SharedLinkView revoke(@PathVariable Long id) {
        return links.revoke(id);
    }
}
