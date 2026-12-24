package lk.timbertrack.felling.fr17_log_tags.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import java.util.List;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogTagView;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TagLogsRequest;
import lk.timbertrack.felling.fr17_log_tags.service.LogTagService;
import lk.timbertrack.felling.fr17_log_tags.service.LogTagsExtrasService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-17 Log tags: report, search, print and workflow endpoints (see LogTagsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-17 Log tags")
public class LogTagsExtrasController {

    private final LogTagsExtrasService service;
    private final LogTagService logTags;

    public LogTagsExtrasController(LogTagsExtrasService service, LogTagService logTags) {
        this.service = service;
        this.logTags = logTags;
    }

    @PostMapping("/felling/felled-trees/{id}/logs")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Tag the logs of a felled tree", description = "Gives every log the next unique log ID (BR-03) and moves the "
            + "felled tree to LOGGED. 409 ALREADY_TAGGED when the tree already has live logs, 409 TREE_VOIDED for a voided record.")
    public List<LogTagView> tag(@PathVariable Long id, @Validated @RequestBody TagLogsRequest request) {
        return logTags.tag(id, request);
    }

    @GetMapping("/felling/logs/{id}/label")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Printable QR tag of a log (PDF)")
    public ResponseEntity<byte[]> label(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("log-tag-" + id + ".pdf").build().toString())
                .body(service.label(id));
    }
}
