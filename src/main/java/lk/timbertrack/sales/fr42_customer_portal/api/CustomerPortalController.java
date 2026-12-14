package lk.timbertrack.sales.fr42_customer_portal.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr42_customer_portal.service.CustomerPortalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-42 Customer portal (WR-09): report, search, print and workflow endpoints (see CustomerPortalService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-42 Customer portal (WR-09)")
public class CustomerPortalController {

    private final CustomerPortalService service;

    public CustomerPortalController(CustomerPortalService service) {
        this.service = service;
    }

    @GetMapping("/sales/portal-access")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Customers and their portal access state", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-42 is done.")
    public JsonNode listAccess(@RequestParam Map<String, String> params) {
        return service.listAccess(params);
    }

    @PutMapping("/sales/portal-access/{customerId}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Grant or revoke portal access: create or deactivate a CUSTOMER user linked by users.customer_id", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-42 is done.")
    public JsonNode setAccess(@PathVariable Long customerId, @RequestBody(required = false) JsonNode body) {
        return service.setAccess(customerId, body);
    }

    @GetMapping("/portal/account")
    @Operation(summary = "Portal home for the signed-in customer: orders, invoices, balance", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-42 is done.")
    public JsonNode account(@RequestParam Map<String, String> params) {
        return service.account(params);
    }

    @GetMapping("/portal/cases")
    @Operation(summary = "The signed-in customer's cases", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-42 is done.")
    public JsonNode myCases(@RequestParam Map<String, String> params) {
        return service.myCases(params);
    }

    @PostMapping("/portal/cases")
    @Operation(summary = "Customer raises a return or complaint (creates a sales.cases row, channel PORTAL)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-42 is done.")
    public JsonNode raiseCase(@RequestBody(required = false) JsonNode body) {
        return service.raiseCase(body);
    }
}
