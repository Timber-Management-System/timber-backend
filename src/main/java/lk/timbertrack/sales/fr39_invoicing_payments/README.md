# FR-39 Invoicing and payments

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr39_invoicing_payments` |
| Java package | `lk.timbertrack.sales.fr39_invoicing_payments` |
| Frontend folder | `src/modules/sales/fr-39-invoicing-payments` in timber-frontend |
| Branch | `feature/fr-39-invoicing-payments` |
| Owner (week plan) | D19 |
| Permission areas | `INVOICES_PAYMENTS`, `CUSTOMERS_SALES` |

Invoices are generated from orders (sequence diagram H), payments are recorded and allocated to invoices (diagram J),
and every sales screen reads one **customer ledger** so they all show the same balances.

## Endpoints

"Either" = the user needs the permission on `INVOICES_PAYMENTS` **or** on `CUSTOMERS_SALES` (sales officers and
accountants both raise invoices and take payments, as on the frontend). The check is `service/SalesAccess.requireAny`.

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/sales/ledger | either READ | The customer ledger: customers, invoices with lines, payments with allocations, credit notes, orders with deliveries, credit overrides, cases |
| GET | /api/v1/sales/invoices/vat-rate | either READ | `{ "vatRatePct": 18 }` from the `finance` settings section |
| GET | /api/v1/sales/invoices/{id} | either READ | One invoice (ledger shape) |
| POST | /api/v1/sales/invoices | either CREATE | Generate an invoice (`customerCode`, `orderRef`, `issueDate`, `lines`, `issue`). `issue: true` issues it at once |
| POST | /api/v1/sales/invoices/{id}/issue | either CREATE | DRAFT → ISSUED, dated today, due after the customer's payment terms |
| POST | /api/v1/sales/invoices/{id}/void | INVOICES_PAYMENTS.APPROVE | → VOID with `reason` (BR-09, 10+ characters) |
| GET | /api/v1/sales/payments/{id} | either READ | One payment (receipt) |
| POST | /api/v1/sales/payments | either CREATE | Record a payment and allocate it (`customerCode`, `date`, `amount`, `method`, `reference`, `allocations`) |
| POST | /api/v1/sales/payments/{id}/clear | INVOICES_PAYMENTS.UPDATE | Cheque PENDING_CLEARANCE → CLEARED |
| POST | /api/v1/sales/payments/{id}/bounce | INVOICES_PAYMENTS.UPDATE | Cheque PENDING_CLEARANCE → BOUNCED (the invoices stay open) |

There is no PDF endpoint: the frontend prints the invoice document page (S-10.x) itself.

## Rules

- An invoice is made from an order that is READY, DISPATCHED or DELIVERED, belongs to the same customer, and has no other
  invoice that is not void (`ORDER_NOT_READY`, `ORDER_CUSTOMER_MISMATCH`, `ORDER_ALREADY_INVOICED`; a unique index backs
  the last one). An invoice without an order is allowed (manual invoice).
- The invoice date is not in the future and not more than a year ago. Due date = issue date + the customer's payment
  terms (30 days when none are set). VAT % = `admin.system_settings` section `finance`, `vatRatePct` (18 by default),
  stored on the invoice so later rate changes don't touch it. Totals are worked out like the frontend's `invoiceTotals`.
- **BR-09**: invoices and payments are never deleted. An issued invoice is not edited: it is voided (only when no live
  payment and no credit note is against it, `HAS_PAYMENTS` / `HAS_CREDIT_NOTES`) or corrected with a credit note (FR-41).
- Payments: anything but cash needs a `reference`; allocations of 0 are skipped; the total allocated is not more than the
  amount (`OVER_ALLOCATED`); each allocation is to an ISSUED invoice of the same customer and not more than it still owes
  (`ALLOCATION_EXCEEDS_BALANCE`). What is still owed counts cleared **and pending** cheques, so one invoice can't be paid
  twice while a cheque is clearing. The rest of a payment stays on the customer's account (`unallocated`).
- Cheques start PENDING_CLEARANCE; everything else is CLEARED at once. Only cleared payments count in the ledger's
  balances and in `invoices.paid_total` (kept up to date for reports).
- Every change is in the audit log (CREATE, ISSUE, VOID, CLEAR, BOUNCE).

Error codes (`service/InvoicingErrorCode`, shown by the frontend as `invoicing.errors.<code>`): UNKNOWN_CUSTOMER,
UNKNOWN_ORDER, ORDER_CUSTOMER_MISMATCH, ORDER_NOT_READY, ORDER_ALREADY_INVOICED, INVALID_INPUT, NOT_EDITABLE,
REASON_REQUIRED, HAS_PAYMENTS, HAS_CREDIT_NOTES, REFERENCE_REQUIRED, OVER_ALLOCATED, ALLOCATION_EXCEEDS_BALANCE.
`details.field` names the form field where there is one.

## For other FRs

- `SalesLedgerService` builds the ledger (`SalesLedgerView`, the frontend's `SalesLedger`). FR-40, FR-41 and FR-42 use
  it and its `customerRef(code)`; FR-42 calls `ledger(customerId)` for one customer's portal.
- Orders, dispatches and customers are read from the FR-35, FR-36 and FR-38 tables by SQL. Orders in DRAFT are left out.
- `SalesAccess.requireAny(...)` is the "either permission" check for the shared sales screens.

## Tables

| Table | Notes |
| --- | --- |
| `sales.invoices` | `tax_rate`, `issued_at/by`, `voided_at/by` added (V2026_12_16_1100) |
| `sales.invoice_lines` | `description`, `species_name` added |
| `sales.payments` | `cleared_at/by`, `bounced_at/by` added; method and reference checks |
| `sales.payment_allocations` | one row per payment and invoice |

The JPA entities in `domain/` and the repositories are kept for reference; the services use SQL.

## Tests

`src/test/java/lk/timbertrack/sales/fr39_invoicing_payments/InvoicingIntegrationTest.java`: invoice an order, issue it,
the allocation rules, a cheque that clears and one that bounces, void with a reason, permissions.
