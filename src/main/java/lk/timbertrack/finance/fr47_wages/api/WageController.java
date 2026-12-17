package lk.timbertrack.finance.fr47_wages.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentInput;
import lk.timbertrack.finance.fr47_wages.api.dto.WageApproveInput;
import lk.timbertrack.finance.fr47_wages.api.dto.WageData;
import lk.timbertrack.finance.fr47_wages.api.dto.WageInput;
import lk.timbertrack.finance.fr47_wages.service.WageAccess;
import lk.timbertrack.finance.fr47_wages.service.WageService;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-47 wage inputs. Wages are personal data: they are shown to finance (INVOICES_PAYMENTS CREATE or APPROVE) and the
 * Auditor only. Workers are kept with /api/v1/finance/workers.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/wages")
@Tag(name = "FR-47 Wages")
public class WageController {

    private final WageService service;

    public WageController(WageService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Workers, wage records of the last year and weekly crew output",
            description = "Needs INVOICES_PAYMENTS:CREATE or APPROVE, or the Auditor role.")
    public WageData data() {
        WageAccess.requireReader();
        return service.data();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Add one worker's week", description = "Stored as the Monday; within 7 days after the week ends (BR-10); "
            + "one record per worker and week. Starts SUBMITTED.")
    public WageData.Record add(@Validated @RequestBody WageInput input) {
        return service.add(input);
    }

    @PostMapping("/{id}/adjustments")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Correct a record", description = "New values with a reason of 10+ characters (BR-09). Old and new values "
            + "are kept and the record needs approval again.")
    public WageData.Record adjust(@PathVariable long id, @Validated @RequestBody WageAdjustmentInput input) {
        return service.adjust(id, input);
    }

    @PostMapping("/approve")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Approve submitted records", description = "Skips records you entered or corrected (BR-07); with a single id "
            + "that is 403 SELF_APPROVAL. Returns the number approved.")
    public int approve(@Validated @RequestBody WageApproveInput input) {
        return service.approve(input.ids());
    }
}
