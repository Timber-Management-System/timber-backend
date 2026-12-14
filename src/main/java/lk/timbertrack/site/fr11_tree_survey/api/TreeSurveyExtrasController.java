package lk.timbertrack.site.fr11_tree_survey.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyExtrasService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-11 Tree survey: report, search, print and workflow endpoints (see TreeSurveyExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-11 Tree survey")
public class TreeSurveyExtrasController {

    private final TreeSurveyExtrasService service;

    public TreeSurveyExtrasController(TreeSurveyExtrasService service) {
        this.service = service;
    }

    @PostMapping("/site-tree/trees/import")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Import a survey CSV (one row per tree)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-11 is done.")
    public JsonNode importCsv(@RequestBody(required = false) JsonNode body) {
        return service.importCsv(body);
    }
}
