package lk.timbertrack.sales.fr40_credit_control.api;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.of;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditOverride;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditControlView;
import lk.timbertrack.sales.fr40_credit_control.api.dto.DecisionInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.HoldInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.LimitInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.OverrideInput;
import lk.timbertrack.sales.fr40_credit_control.api.dto.ReminderInput;
import lk.timbertrack.sales.fr40_credit_control.service.CreditControlService;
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

/**
 * FR-40 credit control (BR-08). Sales and finance share the screen: overrides are asked for and decided by either team
 * (four-eyes, BR-07); holds need INVOICES_PAYMENTS:UPDATE and limit changes INVOICES_PAYMENTS:APPROVE.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/credit-control")
@Tag(name = "FR-40 Credit control")
public class CreditControlController {

    private final CreditControlService service;

    public CreditControlController(CreditControlService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Customer ledger and credit activity", description = "Needs INVOICES_PAYMENTS:READ or CUSTOMERS_SALES:READ.")
    public CreditControlView data() {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.READ), of(Area.CUSTOMERS_SALES, Action.READ));
        return service.data();
    }

    @PostMapping("/overrides")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ask for a credit override for one order", description = "Only when the order takes the customer over the limit; "
            + "not for a customer on hold. Reason of 10+ characters. Needs CREATE on either area.")
    public CreditOverride requestOverride(@Validated @RequestBody OverrideInput input) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.CREATE), of(Area.CUSTOMERS_SALES, Action.CREATE));
        return service.requestOverride(input);
    }

    @PostMapping("/overrides/{id}/decision")
    @Operation(summary = "Approve or reject an override", description = "BR-07: not the requester. A rejection needs a note. "
            + "Needs APPROVE on either area.")
    public CreditOverride decide(@PathVariable long id, @Validated @RequestBody DecisionInput input) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.APPROVE), of(Area.CUSTOMERS_SALES, Action.APPROVE));
        return service.decide(id, input);
    }

    @PostMapping("/customers/{customerCode}/hold")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Put a customer on credit hold or release them", description = "Reason of 10+ characters; logged.")
    public void hold(@PathVariable String customerCode, @Validated @RequestBody HoldInput input) {
        service.setHold(customerCode, input);
    }

    @PutMapping("/customers/{customerCode}/limit")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Change the credit limit", description = "0 = cash only. Reason of 10+ characters; old and new limit logged.")
    public void limit(@PathVariable String customerCode, @Validated @RequestBody LimitInput input) {
        service.changeLimit(customerCode, input);
    }

    @PostMapping("/customers/{customerCode}/reminders")
    @Operation(summary = "E-mail a payment reminder", description = "With the customer's open invoices. Needs UPDATE on either area.")
    public void remind(@PathVariable String customerCode, @Validated @RequestBody(required = false) ReminderInput input) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.UPDATE), of(Area.CUSTOMERS_SALES, Action.UPDATE));
        service.remind(customerCode, input == null ? null : input.note());
    }
}
