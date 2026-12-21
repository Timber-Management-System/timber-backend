package lk.timbertrack.felling.fr19_offline_capture.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.CaptureEntryRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.CaptureOutcome;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.ResolveConflictRequest;
import lk.timbertrack.felling.fr19_offline_capture.service.FieldCaptureService;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-19 entries sent one by one from the offline capture page (the batch endpoint is POST /field-capture/sync). */
@RestController
@RequestMapping(ApiPaths.V1 + "/field-capture/entries")
@Tag(name = "FR-19 Offline field capture")
public class FieldCaptureController {

    private final FieldCaptureService service;

    public FieldCaptureController(FieldCaptureService service) {
        this.service = service;
    }

    @PostMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Send one entry captured offline",
            description = "TREE_SURVEY, FELLING_LOG or LOG_TAG. Answers SYNCED, CONFLICT or QUOTA_HOLD. Sending the same clientId again "
                    + "returns the first answer and never saves twice.")
    public CaptureOutcome send(@Validated @RequestBody CaptureEntryRequest body) {
        return service.receive(body);
    }

    @PostMapping("/{clientId}/resolve")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Resolve an entry in conflict", description = "KEEP_DEVICE writes the phone's values over the server's log "
            + "(audited, BR-09); KEEP_SERVER keeps the server's values.")
    public CaptureOutcome resolve(@PathVariable String clientId, @Validated @RequestBody ResolveConflictRequest body) {
        return service.resolve(clientId, body);
    }

    @PostMapping("/{clientId}/notify-compliance")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Tell the compliance officers about a log held on the permit quota (FR-56, once)")
    public void notifyCompliance(@PathVariable String clientId) {
        service.notifyCompliance(clientId);
    }
}
