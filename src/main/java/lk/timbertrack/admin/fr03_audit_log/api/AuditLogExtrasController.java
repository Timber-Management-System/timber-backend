package lk.timbertrack.admin.fr03_audit_log.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.admin.fr03_audit_log.service.AuditLogExtrasService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-03 Audit log: report, search, print and workflow endpoints (see AuditLogExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-03 Audit log")
public class AuditLogExtrasController {

    private final AuditLogExtrasService service;

    public AuditLogExtrasController(AuditLogExtrasService service) {
        this.service = service;
    }

    @GetMapping("/audit-logs/export")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Download the filtered audit log as CSV", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-03 is done.")
    public JsonNode exportCsv(@RequestParam Map<String, String> params) {
        return service.exportCsv(params);
    }
}
