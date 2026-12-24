package lk.timbertrack.sales.fr38_dispatch.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchDesk;
import lk.timbertrack.sales.fr38_dispatch.service.DispatchDeskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/sales/dispatches/desk")
@Tag(name = "FR-38 Dispatch")
public class DispatchDeskController {

    private final DispatchDeskService service;

    public DispatchDeskController(DispatchDeskService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Sales orders with their deliveries, and the vehicles to choose from")
    public DispatchDesk.View view() {
        return service.view();
    }

    @PutMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Plan, send or deliver the delivery of a sales order")
    public DispatchDesk.Order save(@RequestBody DispatchDesk.Save in) {
        return service.save(in);
    }
}
