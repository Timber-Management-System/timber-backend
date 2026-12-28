package lk.timbertrack.admin.fr57_master_data.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRulesInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRulesView;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeView;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonRequest;
import lk.timbertrack.admin.fr57_master_data.service.GradeService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-57 grades (S-12.7) and grade rules (S-22.4). Every signed-in user may read. No delete (BR-09). */
@RestController
@RequestMapping(ApiPaths.V1 + "/master-data")
@Tag(name = "FR-57 Master data")
public class GradeController {

    private final GradeService service;

    public GradeController(GradeService service) {
        this.service = service;
    }

    @GetMapping("/grades")
    @Operation(summary = "All grades, sawn timber first")
    public List<GradeView> list() {
        return service.list();
    }

    @PostMapping("/grades")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Add a grade", description = "409 DUPLICATE_CODE; codes are never reused.")
    public GradeView create(@Validated @RequestBody GradeInput body) {
        return service.create(body);
    }

    @PutMapping("/grades/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Edit, deactivate or reactivate a grade")
    public GradeView update(@PathVariable long id, @Validated @RequestBody GradeInput body) {
        return service.update(id, body);
    }

    @GetMapping("/grade-rules")
    @Operation(summary = "The limits in force and any change waiting for approval")
    public GradeRulesView rules() {
        return service.rules();
    }

    @PostMapping("/grade-rules")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Submit new limits for approval", description = "409 APPROVAL_PENDING while a change is waiting; "
            + "422 GRADE_RULES unless every active sawn grade is listed once.")
    public GradeRulesView submit(@Validated @RequestBody GradeRulesInput body) {
        return service.submit(body);
    }

    @PostMapping("/grade-rules/{id}/approve")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Approve waiting limits (not your own)")
    public GradeRulesView approve(@PathVariable long id) {
        return service.approve(id);
    }

    @PostMapping("/grade-rules/{id}/reject")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Reject or withdraw waiting limits, with a reason")
    public GradeRulesView reject(@PathVariable long id, @Validated @RequestBody ReasonRequest body) {
        return service.reject(id, body.reason());
    }
}
