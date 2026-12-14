package lk.timbertrack.reporting.fr55_export_scheduled.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportRunResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ReportRunService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-55 Export and scheduled reports: REST endpoints for reporting.report_runs.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/reports/runs")
@Tag(name = "FR-55 Export and scheduled reports")
public class ReportRunController {

    private final ReportRunService service;

    public ReportRunController(ReportRunService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "List report runs", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ReportRunResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Get one report run")
    public ReportRunResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
