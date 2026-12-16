# FR-40 Credit control

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr40_credit_control` |
| Java package | `lk.timbertrack.sales.fr40_credit_control` |
| Frontend folder | `src/modules/sales/fr-40-credit-control` in timber-frontend |
| Branch | `feature/fr-40-credit-control` |
| Owner (week plan) | D20 |
| Permission areas | `INVOICES_PAYMENTS`, `CUSTOMERS_SALES` |

BR-08: a customer's **exposure** (unpaid issued invoices + orders not invoiced yet) stays within their credit limit
(0 = cash only), and a customer **on hold** gets no new orders or dispatches. An order over the limit goes through only
with an **override** that a second person approved (BR-07). Every hold, limit change and reminder is logged (BR-09).

## Endpoints

"Either" = the permission on `INVOICES_PAYMENTS` or on `CUSTOMERS_SALES` (as on the frontend's `useCreditAccess`).

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/sales/credit-control | either READ | `{ ledger, events }`: the FR-39 customer ledger and the credit activity log (newest 500) |
| POST | /api/v1/sales/credit-control/overrides | either CREATE | Ask to let one order through (`customerCode`, `orderRef`, `reason`) |
| POST | /api/v1/sales/credit-control/overrides/{id}/decision | either APPROVE | `decision` APPROVED or REJECTED, `note` (needed to reject) |
| POST | /api/v1/sales/credit-control/customers/{code}/hold | INVOICES_PAYMENTS.UPDATE | `onHold` true / false with a `reason` |
| PUT | /api/v1/sales/credit-control/customers/{code}/limit | INVOICES_PAYMENTS.APPROVE | New `creditLimit` with a `reason`; old and new are logged |
| POST | /api/v1/sales/credit-control/customers/{code}/reminders | either UPDATE | E-mails a payment reminder with the open invoices (`note` optional) |

## Rules

- Exposure = issued invoices less cleared payments and approved credit notes, plus orders past DRAFT, not cancelled and
  without a live invoice: the same sums as the frontend's `customerPosition`.
- An override is only for an order that is not invoiced, delivered or cancelled (`ORDER_NOT_ELIGIBLE`), once per order
  (`ALREADY_REQUESTED`, backed by a unique index), only when the order really takes the customer over the limit
  (`NOT_NEEDED`), and never for a customer on hold (`CUSTOMER_ON_HOLD`: release the hold first).
- BR-07: whoever asked does not decide (`SELF_APPROVAL`, also a database check). A rejection needs a note of 10+ characters.
- Reasons (hold, release, limit, override) are 10+ characters (`REASON_REQUIRED`). Setting a hold that is already set,
  or the limit it already has, is `NOT_NEEDED`. Limits are 0 to 1 000 000 000 000 LKR in cents (`INVALID_LIMIT`).
- Reminders need the customer's e-mail (`NO_EMAIL`); the mail is sent after the commit (`CreditReminderMailer`) and a
  mail error never undoes the logged reminder.
- Credit events: HOLD, RELEASE, LIMIT (with `from` / `to`), REMINDER. Also in the audit log.

## For other FRs

- **FR-36 orders and FR-38 dispatch**: call `CreditControlService.requireCredit(orderId)` before confirming an order or
  dispatching it. It throws BR-08 (`CREDIT_HOLD`, 422) when the customer is on hold, or when the order takes them over the
  limit and has no approved override. A hold blocks even an approved override.
- `CreditControlService.position(customerId)` gives the limit, hold, outstanding and uninvoiced amounts.

## Tables

| Table | Notes |
| --- | --- |
| `sales.credit_overrides` | `decision_note`, `decided_at` added; four-eyes and reason checks; one open request per order |
| `sales.credit_events` | `at` required; event HOLD / RELEASE / LIMIT / REMINDER |
| `sales.customers` | (FR-35) `on_hold`, `hold_reason`, `credit_limit` are changed here |

## Tests

`src/test/java/lk/timbertrack/sales/fr40_credit_control/CreditControlIntegrationTest.java`: override request and
four-eyes decision, BR-08 with and without the override and with a hold, limit changes, reminders, permissions.
