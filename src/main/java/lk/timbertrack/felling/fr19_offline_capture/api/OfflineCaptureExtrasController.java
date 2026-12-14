package lk.timbertrack.felling.fr19_offline_capture.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr19_offline_capture.service.OfflineCaptureExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-19 Offline field capture (WR-05): report, search, print and workflow endpoints (see OfflineCaptureExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-19 Offline field capture (WR-05)")
public class OfflineCaptureExtrasController {

    private final OfflineCaptureExtrasService service;

    public OfflineCaptureExtrasController(OfflineCaptureExtrasService service) {
        this.service = service;
    }

    @GetMapping("/field-capture/reference")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-19 is done.")
    public JsonNode reference(@RequestParam Map<String, String> params) {
        return service.reference(params);
    }

    @PostMapping("/field-capture/sync")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Receive a batch of offline entries", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-19 is done.")
    public JsonNode sync(@RequestBody(required = false) JsonNode body) {
        return service.sync(body);
    }
}
