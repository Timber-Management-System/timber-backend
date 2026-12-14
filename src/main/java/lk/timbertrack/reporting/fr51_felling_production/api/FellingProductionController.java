package lk.timbertrack.reporting.fr51_felling_production.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr51_felling_production.service.FellingProductionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-51 Felling and production report: report, search, print and workflow endpoints (see FellingProductionService). */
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
    @Operation(summary = "Trees felled, logs, m3 in and out, recovery %, wastage, by period and site", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-51 is done.")
    public JsonNode report(@RequestParam Map<String, String> params) {
        return service.report(params);
    }
}
