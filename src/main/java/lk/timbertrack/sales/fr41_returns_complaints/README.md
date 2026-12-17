# FR-41 Returns and complaints

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr41_returns_complaints` |
| Java package | `lk.timbertrack.sales.fr41_returns_complaints` |
| Frontend folder | `src/modules/sales/fr-41-returns-complaints` in timber-frontend |
| Branch | `feature/fr-41-returns-complaints` |
| Owner (week plan) | D20 |
| Permission areas | `CUSTOMERS_SALES`, `INVENTORY`, `INVOICES_PAYMENTS` |

A customer's **return** (goods sent back against an invoice) or **complaint** (late delivery, billing, quality ...) is a
case with a 7-day target date:

```
raised ── INSPECTION (returns, and complaints with goods to check) or OPEN
  INSPECTION ── yard inspection ──> OPEN          (RESTOCK goes back into stock now)
  OPEN ── resolution proposed ──> AWAITING_APPROVAL (credit note, replacement, write-off, re-grade)
                              └─> RESOLVED          (nothing to approve)
  AWAITING_APPROVAL ── approved by someone else (BR-07) ──> RESOLVED  (re-grade goes into stock as grade C)
                    └─ rejected with a note ──────────────> OPEN
  OPEN / INSPECTION ── claim rejected with a reason ──> REJECTED
  RESOLVED / REJECTED ── close ──> CLOSED
```

Nothing is deleted (BR-09). Cases are listed with the customer ledger (`GET /api/v1/sales/ledger`, field `cases`), so
balances, credit notes and cases always agree across FR-39 to FR-42.

## Endpoints

Every call returns the case as the ledger shows it (`SalesLedgerView.Case`).

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/sales/cases/{id} | CUSTOMERS_SALES or INVOICES_PAYMENTS READ | One case |
| POST | /api/v1/sales/cases | CUSTOMERS_SALES.CREATE | Raise a case: `type`, `customerCode`, `invoiceId`, `category`, `channel`, `description`, `items`, `needsInspection` |
| POST | /api/v1/sales/cases/{id}/inspection | INVENTORY.UPDATE | `acceptedM3`, `condition` (RESTOCK, REGRADE, WRITE_OFF), `notes` |
| POST | /api/v1/sales/cases/{id}/resolution | CUSTOMERS_SALES.UPDATE | `type` (CREDIT_NOTE, REPLACEMENT, NO_ACTION), `amount`, `note` |
| POST | /api/v1/sales/cases/{id}/resolution/decision | CUSTOMERS_SALES, INVOICES_PAYMENTS or INVENTORY APPROVE | `decision` APPROVED or REJECTED, `note` (needed to reject) |
| POST | /api/v1/sales/cases/{id}/messages | CUSTOMERS_SALES.UPDATE | `text`, `external` (true = shown to the customer in the portal) |
| POST | /api/v1/sales/cases/{id}/reject | CUSTOMERS_SALES.UPDATE | Reject the claim with a `reason`; the customer sees it |
| POST | /api/v1/sales/cases/{id}/close | CUSTOMERS_SALES.UPDATE | Close a resolved or rejected case |

## Rules

- A return names an **issued invoice of the customer** (`WRONG_INVOICE` otherwise, `INVOICE_REQUIRED` without one) and
  at least one item (`NO_ITEMS`). Each item is an invoice line, by its description, with a quantity above 0 and not
  more than invoiced (`BAD_QUANTITY`). The unit price is taken from the invoice line, not from the request.
- Description and proposal notes need 5+ characters (`TEXT_REQUIRED`); rejections need 10+ (`REASON_REQUIRED`, BR-09).
- The inspection accepts at most what was claimed, in m³ to 3 decimals (`ACCEPTED_TOO_HIGH`). One per case.
- A **credit note** needs the case to name an invoice, an amount above 0 (`AMOUNT_REQUIRED`) and at most the invoice
  total less the other credit notes that are not void (`AMOUNT_TOO_HIGH`). It is created SUBMITTED with the proposal;
  approving the resolution approves it (FR-39 balances and FR-40 exposure drop straight away), rejecting voids it.
- **Approval (BR-07):** credit notes, replacements, and any write-off or re-grade need a second person. The proposer gets
  `SELF_APPROVAL`; yard approvers (INVENTORY APPROVE only) may approve write-offs and re-grades but not credit notes
  (`NOT_AN_APPROVER`). A step in the wrong status is `WRONG_STATUS` (409).

## Stock (FR-31)

`ReturnStockReceipt` puts accepted timber back into stock: a stock line `RET-<case no>` in location `RETURNS` (made on
first use) and a posted `RECEIVE` movement with `reference_type = 'SALES_CASE'`. RESTOCK keeps the invoice line's grade
and is received when the inspection is saved; REGRADE goes in as grade C once approved; WRITE_OFF never re-enters
stock. The movement id is on the inspection (`stockMovementId`). It writes the inventory tables with SQL because FR-31
has no receipt API yet; when it has one, call it from `ReturnStockReceipt` instead.

## For the customer portal (FR-42)

`CaseService.createFromPortal(input, customer)` raises a case for the signed-in customer (channel PORTAL; a return may
come without items, and the description is also the customer's first message).
`external = false` messages are internal notes and must not be shown in the portal.

## Tables

| Table | What this FR added (`V2026_12_16_1300__fr41_returns_and_complaints.sql`) |
| --- | --- |
| `sales.cases` | Checks on type, channel, category, description; a return needs an invoice; FK on assigned_to |
| `sales.case_items` | `description`, `unit_price`; quantity above 0 |
| `sales.case_inspections` | `accepted_m3`, `stock_movement_id`; condition check; one per case |
| `sales.case_resolutions` | `credit_note_id`, `decision_note`, `decided_at`; type and status checks; one PENDING per case |
| `sales.case_messages` | Body required; FK on author |
| `sales.credit_notes` | `decision_note`, `decided_at`; amount above 0 |

Tests: `src/test/java/lk/timbertrack/sales/fr41_returns_complaints/ReturnsIntegrationTest.java`.
