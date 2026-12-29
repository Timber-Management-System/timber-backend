package lk.timbertrack.sawmill.fr28_quality_grading.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionDesk;
import lk.timbertrack.sawmill.fr28_quality_grading.service.InspectionDeskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/quality-grading/desk")
@Tag(name = "FR-28 Quality grading")
public class InspectionDeskController {

    private final InspectionDeskService service;

    public InspectionDeskController(InspectionDeskService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Inspections, production batches and the choices of the wizard")
    public InspectionDesk.View view() {
        return service.view();
    }

    @PutMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Save an inspection as a draft or submit it")
    public InspectionDesk.Record save(@RequestBody InspectionDesk.Save in) {
        return service.save(in);
    }
}
