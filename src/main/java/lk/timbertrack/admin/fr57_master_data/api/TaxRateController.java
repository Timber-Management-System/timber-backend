package lk.timbertrack.admin.fr57_master_data.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.TaxRateInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.TaxRateView;
import lk.timbertrack.admin.fr57_master_data.service.TaxRateService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-57 tax rates (S-12.10). Every signed-in user may read; changes need USERS_SETTINGS rights. No delete (BR-09). */
@RestController
@RequestMapping(ApiPaths.V1 + "/master-data/tax-rates")
@Tag(name = "FR-57 Master data")
public class TaxRateController {

    private final TaxRateService service;

    public TaxRateController(TaxRateService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "All tax rates, waiting ones first, then newest")
    public List<TaxRateView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Propose a tax rate", description = "It stays PENDING until another user approves it (BR-07). "
            + "409 DUPLICATE_CODE; 422 TAX_RATE_DATE when it does not start after the approved rate.")
    public TaxRateView create(@Validated @RequestBody TaxRateInput body) {
        return service.create(body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Approve a waiting rate (not your own)")
    public TaxRateView approve(@PathVariable long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Reject or withdraw a waiting rate, with a reason")
    public TaxRateView reject(@PathVariable long id, @Validated @RequestBody ReasonRequest body) {
        return service.reject(id, body.reason());
    }
}
