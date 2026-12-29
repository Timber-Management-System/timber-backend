package lk.timbertrack.felling.fr19_offline_capture.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.OfflineReferenceResponse;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncResponse;
import lk.timbertrack.felling.fr19_offline_capture.service.OfflineCaptureExtrasService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-19 Offline field capture (WR-05): the offline reference data and the sync of captured entries. */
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
    @Operation(summary = "Everything the phone needs offline: active permits, open lots, approved trees, species and volume settings",
            description = "Optional filter: siteId.")
    public OfflineReferenceResponse reference(@RequestParam Map<String, String> params) {
        return service.reference(params);
    }

    @PostMapping("/field-capture/sync")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Receive a batch of offline entries",
            description = "Up to 200 entries (FELLED_TREE, LOG). Idempotent by clientUuid. Each entry gets its own result: "
                    + "SYNCED, PENDING (its felled tree has not arrived yet), FAILED, CONFLICT or QUOTA_HOLD.")
    public SyncResponse sync(@Validated @RequestBody SyncRequest body) {
        return service.sync(body);
    }
}
