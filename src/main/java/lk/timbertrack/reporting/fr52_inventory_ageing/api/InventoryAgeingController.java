package lk.timbertrack.reporting.fr52_inventory_ageing.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingResponse;
import lk.timbertrack.reporting.fr52_inventory_ageing.service.InventoryAgeingService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-52 Inventory ageing report. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-52 Inventory ageing report")
public class InventoryAgeingController {

    private final InventoryAgeingService service;

    public InventoryAgeingController(InventoryAgeingService service) {
        this.service = service;
    }

    @GetMapping("/reports/inventory-ageing")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Stock by age bucket (0-30, 31-60, 61-90, 90+ days) and status")
    public InventoryAgeingResponse report(
            @ParameterObject PageQuery page,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bucket) {
        return service.report(page, locationId, status, bucket, page == null ? null : page.sort());
    }
}
