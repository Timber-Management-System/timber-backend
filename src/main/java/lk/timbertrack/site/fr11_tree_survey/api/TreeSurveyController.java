package lk.timbertrack.site.fr11_tree_survey.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeFormOptions;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeImportResult;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeInput;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeView;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** FR-11 tree survey (screen S-03.3). No delete (BR-09). Approval is FR-12, felling FR-16. */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/trees")
@Tag(name = "FR-11 Tree survey")
public class TreeSurveyController {

    private final TreeSurveyService service;

    public TreeSurveyController(TreeSurveyService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List surveyed trees", description = "q = tag, species, site or lot. Filters: siteLotId, species, status, surveyedBy.")
    public PageResponse<TreeView> list(@ParameterObject PageQuery page, @RequestParam(required = false) Long siteLotId,
            @RequestParam(required = false) String species, @RequestParam(required = false) String status,
            @RequestParam(required = false) String surveyedBy) {
        return service.list(page, siteLotId, species, status, surveyedBy);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Species (with the BR-02 flag), open lots and the volume estimate settings")
    public TreeFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one tree")
    public TreeView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Record a surveyed tree", description = "A protected species is saved as PROTECTED (BR-02); others as PENDING_APPROVAL.")
    public TreeView create(@Validated @RequestBody TreeInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Correct a tree", description = "Pending, rejected or protected trees only (409 NOT_EDITABLE). A rejected tree goes back for approval.")
    public TreeView update(@PathVariable Long id, @Validated @RequestBody TreeInput input) {
        return service.update(id, input);
    }

    @PostMapping(path = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Upload the tree's photo (PNG, JPEG or WEBP)")
    public TreeView uploadPhoto(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return service.uploadPhoto(id, file);
    }

    @GetMapping("/{id}/photo")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Download the tree's photo")
    public ResponseEntity<Resource> photo(@PathVariable Long id) {
        TreeSurveyService.PhotoFile file = service.photo(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.meta().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(file.meta().originalName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file.path()));
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Import a survey CSV (one row per tree)", description = "Columns: site, lot, species, girth_cm, height_m, latitude, "
            + "longitude, notes, photo. Any bad row = nothing saved (422 IMPORT_FAILED, details.errors).")
    public TreeImportResult importCsv(@RequestPart("file") MultipartFile file) {
        return service.importCsv(file);
    }
}
