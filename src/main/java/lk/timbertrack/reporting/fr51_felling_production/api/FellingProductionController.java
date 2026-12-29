package lk.timbertrack.reporting.fr51_felling_production.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.fr51_felling_production.service.FellingProductionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-51 Felling, production and yield report. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-51 Felling and production report")
public class FellingProductionController {

    private final FellingProductionService service;

    public FellingProductionController(FellingProductionService service) {
        this.service = service;
    }

    @GetMapping("/reports/felling-production")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Trees felled, logs and m³; sawmill input, output, yield and wastage",
            description = "from and to (yyyy-MM-dd) are optional (default: the last two years). format=json (default), csv or pdf.")
    public ResponseEntity<?> report(@RequestParam Map<String, String> params) {
        ReportExport.Format format = ReportExport.format(params);
        return format == ReportExport.Format.JSON ? ResponseEntity.ok(service.report(params)) : service.file(format, params);
    }
}
