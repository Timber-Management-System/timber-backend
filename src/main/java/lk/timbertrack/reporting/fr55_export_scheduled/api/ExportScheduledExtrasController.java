package lk.timbertrack.reporting.fr55_export_scheduled.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ExportScheduledExtrasService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-55 Export and scheduled reports: report, search, print and workflow endpoints (see ExportScheduledExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-55 Export and scheduled reports")
public class ExportScheduledExtrasController {

    private final ExportScheduledExtrasService service;

    public ExportScheduledExtrasController(ExportScheduledExtrasService service) {
        this.service = service;
    }

    @PostMapping("/reports/runs/{id}/share")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Create a time-limited share link (store only the SHA-256 of the token in shared_links)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-55 is done.")
    public JsonNode share(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
        return service.share(id, body);
    }

    @PostMapping("/reports/schedules/{id}/run-now")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Run a schedule immediately", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-55 is done.")
    public JsonNode runNow(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
        return service.runNow(id, body);
    }
}
