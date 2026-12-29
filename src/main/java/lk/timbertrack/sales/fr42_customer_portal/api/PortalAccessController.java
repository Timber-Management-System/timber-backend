package lk.timbertrack.sales.fr42_customer_portal.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.ReasonRequest;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalAccessRow;
import lk.timbertrack.sales.fr42_customer_portal.service.PortalAccessService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-42 S-24.9 portal access for staff: invite, suspend and reactivate customers. */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/portal-access")
@Tag(name = "FR-42 Customer portal access")
public class PortalAccessController {

    private final PortalAccessService service;

    public PortalAccessController(PortalAccessService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Customers and their portal access")
    public List<PortalAccessRow> list() {
        return service.list();
    }

    @PostMapping("/{customerCode}/invite")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Send or resend the portal invite", description = "E-mails a 24-hour code to the contact e-mail; the first "
            + "invite creates the customer's sign-in.")
    public PortalAccessRow invite(@PathVariable String customerCode) {
        return service.invite(customerCode);
    }

    @PostMapping("/{customerCode}/suspend")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Suspend portal access", description = "Reason of 10+ characters; ends the customer's sessions.")
    public void suspend(@PathVariable String customerCode, @Validated @RequestBody ReasonRequest input) {
        service.suspend(customerCode, input.reason());
    }

    @PostMapping("/{customerCode}/reactivate")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Reactivate suspended portal access", description = "Reason of 10+ characters.")
    public void reactivate(@PathVariable String customerCode, @Validated @RequestBody ReasonRequest input) {
        service.reactivate(customerCode, input.reason());
    }
}
