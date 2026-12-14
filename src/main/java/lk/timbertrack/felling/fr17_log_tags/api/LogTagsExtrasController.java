package lk.timbertrack.felling.fr17_log_tags.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr17_log_tags.service.LogTagsExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-17 Log tags: report, search, print and workflow endpoints (see LogTagsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-17 Log tags")
public class LogTagsExtrasController {

    private final LogTagsExtrasService service;

    public LogTagsExtrasController(LogTagsExtrasService service) {
        this.service = service;
    }

    @GetMapping("/felling/logs/{id}/label")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Printable QR label (PDF) for one log tag", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-17 is done.")
    public JsonNode label(@PathVariable Long id, @RequestParam Map<String, String> params) {
        return service.label(id, params);
    }
}
