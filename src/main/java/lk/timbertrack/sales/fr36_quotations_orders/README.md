# FR-36 Quotations and orders

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr36_quotations_orders` |
| Java package | `lk.timbertrack.sales.fr36_quotations_orders` |
| Frontend folder | `src/modules/sales/fr-36-quotations-orders` in timber-frontend |
| Branch | `feature/fr-36-quotations-orders` |
| Owner (week plan) | D17 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/quotations | CUSTOMERS_SALES.READ | Works | List sales.quotations (paging, filters, sort, q) |
| GET | /api/v1/sales/quotations/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/quotations | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/quotations/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/quotations/{id}/submit | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DRAFT → PENDING. Send for approval (needed when discount is above the price list max). |
| POST | /api/v1/sales/quotations/{id}/approve | CUSTOMERS_SALES.APPROVE | Works + TODO checks | PENDING → APPROVED. Approve the discount. BR-07 maker-checker. |
| POST | /api/v1/sales/quotations/{id}/send | CUSTOMERS_SALES.UPDATE | Works + TODO checks | APPROVED → SENT. Mark as sent to the customer. |
| POST | /api/v1/sales/quotations/{id}/convert | CUSTOMERS_SALES.CREATE | 501 TODO | Convert an APPROVED or SENT quotation into a sales order (copy the lines, set CONVERTED). |
| GET | /api/v1/sales/quotations/{id}/lines | CUSTOMERS_SALES.READ | Works | List sales.quotation_lines |
| POST | /api/v1/sales/quotations/{id}/lines | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.quotation_lines row |
| GET | /api/v1/sales/orders | CUSTOMERS_SALES.READ | Works | List sales.sales_orders (paging, filters, sort, q) |
| GET | /api/v1/sales/orders/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/orders | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/orders/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/orders/{id}/confirm | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DRAFT → CONFIRMED. Confirm: BR-08 credit limit / hold, BR-05 reserve stock for each line. |
| POST | /api/v1/sales/orders/{id}/cancel | CUSTOMERS_SALES.APPROVE | Works + TODO checks | DRAFT/CONFIRMED → CANCELLED. Cancel with a reason (store it in cancel_reason) and release reservations. |
| GET | /api/v1/sales/orders/{id}/lines | CUSTOMERS_SALES.READ | Works | List sales.sales_order_lines |
| POST | /api/v1/sales/orders/{id}/lines | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.sales_order_lines row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.quotations` | `Quotation` | `domain/Quotation.java` |
| `sales.quotation_lines` | `QuotationLine` | `domain/QuotationLine.java` |
| `sales.sales_orders` | `SalesOrder` | `domain/SalesOrder.java` |
| `sales.sales_order_lines` | `SalesOrderLine` | `domain/SalesOrderLine.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`
- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-08** orders over the credit limit, or for a customer on hold, need an approved override: `businessrules/br08_credit_limit/CreditLimitRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/QuotationService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/QuotationService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/QuotationService.java` → `submit`: Send for approval (needed when discount is above the price list max).
- [ ] `service/QuotationService.java` → `approve`: call BR-07 before the status changes. Approve the discount. BR-07 maker-checker.
- [ ] `service/QuotationService.java` → `send`: Mark as sent to the customer.
- [ ] `service/QuotationService.java` → `convert` (now 501): Convert an APPROVED or SENT quotation into a sales order (copy the lines, set CONVERTED).
- [ ] `service/QuotationService.java` → `addQuotationLine`: check the parent status allows new lines.
- [ ] `service/SalesOrderService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SalesOrderService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SalesOrderService.java` → `confirm`: call BR-05, BR-08 before the status changes. Confirm: BR-08 credit limit / hold, BR-05 reserve stock for each line.
- [ ] `service/SalesOrderService.java` → `cancel`: Cancel with a reason (store it in cancel_reason) and release reservations.
- [ ] `service/SalesOrderService.java` → `addSalesOrderLine`: check the parent status allows new lines.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr36_quotations_orders/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-36)` and `NotImplementedYetException`.

## Folder layout

```
fr36_quotations_orders/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-36-quotations-orders` works against your endpoints.
