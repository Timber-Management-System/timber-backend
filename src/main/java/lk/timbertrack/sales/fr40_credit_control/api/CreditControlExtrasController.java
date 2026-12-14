package lk.timbertrack.sales.fr40_credit_control.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr40_credit_control.service.CreditControlExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-40 Credit control: report, search, print and workflow endpoints (see CreditControlExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-40 Credit control")
public class CreditControlExtrasController {

    private final CreditControlExtrasService service;

    public CreditControlExtrasController(CreditControlExtrasService service) {
        this.service = service;
    }

    @GetMapping("/sales/credit-control")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Per customer: limit, outstanding, overdue buckets, on hold", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-40 is done.")
    public JsonNode overview(@RequestParam Map<String, String> params) {
        return service.overview(params);
    }

    @PostMapping("/sales/credit-control/{customerId}/hold")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Put a customer on hold (customers.on_hold, hold_reason) and add a credit_events row", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-40 is done.")
    public JsonNode hold(@PathVariable Long customerId, @RequestBody(required = false) JsonNode body) {
        return service.hold(customerId, body);
    }

    @PostMapping("/sales/credit-control/{customerId}/release")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Release the hold and add a credit_events row", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-40 is done.")
    public JsonNode release(@PathVariable Long customerId, @RequestBody(required = false) JsonNode body) {
        return service.release(customerId, body);
    }
}
