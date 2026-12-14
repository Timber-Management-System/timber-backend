# FR-39 Invoicing and payments

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr39_invoicing_payments` |
| Java package | `lk.timbertrack.sales.fr39_invoicing_payments` |
| Frontend folder | `src/modules/sales/fr-39-invoicing-payments` in timber-frontend |
| Branch | `feature/fr-39-invoicing-payments` |
| Owner (week plan) | D19 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/invoices | INVOICES_PAYMENTS.READ | Works | List sales.invoices (paging, filters, sort, q) |
| GET | /api/v1/sales/invoices/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/sales/invoices | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/invoices/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/invoices/{id}/issue | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | DRAFT → ISSUED. Issue the invoice (totals become read-only). |
| POST | /api/v1/sales/invoices/{id}/void | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | DRAFT/ISSUED → VOID. Void with a reason (store it in void_reason). BR-09: never delete; use a credit note for issued invoices. |
| GET | /api/v1/sales/invoices/{id}/lines | INVOICES_PAYMENTS.READ | Works | List sales.invoice_lines |
| POST | /api/v1/sales/invoices/{id}/lines | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Add a sales.invoice_lines row |
| GET | /api/v1/sales/payments | INVOICES_PAYMENTS.READ | Works | List sales.payments (paging, filters, sort, q) |
| GET | /api/v1/sales/payments/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/sales/payments | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/payments/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/payments/{id}/clear | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING_CLEARANCE → CLEARED. Mark the payment cleared by the bank. |
| POST | /api/v1/sales/payments/{id}/bounce | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING_CLEARANCE/CLEARED → BOUNCED. Mark bounced and reverse its allocations. |
| GET | /api/v1/sales/payments/{id}/allocations | INVOICES_PAYMENTS.READ | Works | List sales.payment_allocations |
| POST | /api/v1/sales/payments/{id}/allocations | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Add a sales.payment_allocations row |
| GET | /api/v1/sales/ledger | INVOICES_PAYMENTS.READ | 501 TODO | Customer ledger: invoices, payments, credit notes and running balance. |
| GET | /api/v1/sales/invoices/{id}/pdf | INVOICES_PAYMENTS.READ | 501 TODO | Printable invoice (PDF). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.invoices` | `Invoice` | `domain/Invoice.java` |
| `sales.invoice_lines` | `InvoiceLine` | `domain/InvoiceLine.java` |
| `sales.payments` | `Payment` | `domain/Payment.java` |
| `sales.payment_allocations` | `PaymentAllocation` | `domain/PaymentAllocation.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/InvoiceService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/InvoiceService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/InvoiceService.java` → `issue`: Issue the invoice (totals become read-only).
- [ ] `service/InvoiceService.java` → `void`: call BR-09 before the status changes. Void with a reason (store it in void_reason). BR-09: never delete; use a credit note for issued invoices.
- [ ] `service/InvoiceService.java` → `addInvoiceLine`: check the parent status allows new lines.
- [ ] `service/PaymentService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/PaymentService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/PaymentService.java` → `clear`: Mark the payment cleared by the bank.
- [ ] `service/PaymentService.java` → `bounce`: Mark bounced and reverse its allocations.
- [ ] `service/PaymentService.java` → `addPaymentAllocation`: check the parent status allows new allocations.
- [ ] `service/InvoicingPaymentsExtrasService.java` → `ledger` (now 501): Customer ledger: invoices, payments, credit notes and running balance. Replace `JsonNode` with a DTO record.
- [ ] `service/InvoicingPaymentsExtrasService.java` → `invoicePdf` (now 501): Printable invoice (PDF). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr39_invoicing_payments/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-39)` and `NotImplementedYetException`.

## Folder layout

```
fr39_invoicing_payments/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-39-invoicing-payments` works against your endpoints.
