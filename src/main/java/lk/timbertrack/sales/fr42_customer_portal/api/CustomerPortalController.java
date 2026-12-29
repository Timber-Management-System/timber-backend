package lk.timbertrack.sales.fr42_customer_portal.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalAccount;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalCaseInput;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalMessageInput;
import lk.timbertrack.sales.fr42_customer_portal.service.CustomerPortalService;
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
 * FR-42 customer portal (WR-09), for a signed-in customer. No staff permission is needed: the customer is the one
 * linked to the user (403 NOT_LINKED otherwise) and every answer is limited to their own records.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/portal")
@Tag(name = "FR-42 Customer portal")
public class CustomerPortalController {

    private final CustomerPortalService service;

    public CustomerPortalController(CustomerPortalService service) {
        this.service = service;
    }

    @GetMapping("/account")
    @Operation(summary = "The signed-in customer's account", description = "Orders, invoices (no drafts), payments, approved credit notes "
            + "and cases with the messages meant for the customer.")
    public PortalAccount account() {
        return service.account();
    }

    @PostMapping("/cases")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Raise a complaint or return", description = "Description of 10+ characters; a return names one of the "
            + "customer's issued invoices. It reaches the sales team as a PORTAL case (FR-41).")
    public Case raiseCase(@Validated @RequestBody PortalCaseInput input) {
        return service.raiseCase(input);
    }

    @PostMapping("/cases/{id}/messages")
    @Operation(summary = "Reply on one of the customer's own cases", description = "Not on a closed case.")
    public void reply(@PathVariable long id, @Validated @RequestBody PortalMessageInput input) {
        service.reply(id, input.text());
    }
}
