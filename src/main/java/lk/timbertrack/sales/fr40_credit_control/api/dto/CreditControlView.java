package lk.timbertrack.sales.fr40_credit_control.api.dto;

import java.util.List;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;

/** Everything the credit control screen (S-18.x) needs: the customer ledger and the credit activity log. */
public record CreditControlView(SalesLedgerView ledger, List<CreditEventView> events) {
}
