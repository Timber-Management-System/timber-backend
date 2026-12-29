package lk.timbertrack.reporting.fr53_sales_receivables.service;

import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-53 Sales and receivables report. It reads the same customer ledger as invoicing (FR-39) and credit control
 * (FR-40), so every screen shows the same invoices, balances and ageing.
 */
@Service
public class SalesReceivablesService {

    private final SalesLedgerService ledger;

    public SalesReceivablesService(SalesLedgerService ledger) {
        this.ledger = ledger;
    }

    /** The customer ledger: customers, invoices with lines, payments with allocations, credit notes and orders. */
    @Transactional(readOnly = true)
    public SalesLedgerView report() {
        return ledger.ledger();
    }
}
