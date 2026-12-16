package lk.timbertrack.sales.fr42_customer_portal.api.dto;

import java.math.BigDecimal;
import java.util.List;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditNote;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Invoice;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Order;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Payment;

/**
 * The signed-in customer's own account (the frontend's PortalAccount): only their records, without draft invoices,
 * unapproved credit notes, internal notes, inspections or staff names on approvals.
 */
public record PortalAccount(Customer customer, List<Order> orders, List<Invoice> invoices, List<Payment> payments,
        List<CreditNote> creditNotes, List<Case> cases) {

    public record Customer(String code, String name, String type, BigDecimal creditLimit, int paymentTermsDays, boolean onHold,
            String contactName, String contactEmail, String phone) {
    }
}
