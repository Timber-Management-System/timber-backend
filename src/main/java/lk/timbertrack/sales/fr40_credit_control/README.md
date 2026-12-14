# FR-40 Credit control

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr40_credit_control` |
| Java package | `lk.timbertrack.sales.fr40_credit_control` |
| Frontend folder | `src/modules/sales/fr-40-credit-control` in timber-frontend |
| Branch | `feature/fr-40-credit-control` |
| Owner (week plan) | D19 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/credit-control/events | INVOICES_PAYMENTS.READ | Works | List sales.credit_events (paging, filters, sort, q) |
| GET | /api/v1/sales/credit-control/events/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| GET | /api/v1/sales/credit-control/overrides | INVOICES_PAYMENTS.READ | Works | List sales.credit_overrides (paging, filters, sort, q) |
| GET | /api/v1/sales/credit-control/overrides/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/sales/credit-control/overrides | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/credit-control/overrides/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/credit-control/overrides/{id}/approve | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING → APPROVED. Allow one order over the credit limit. BR-07 maker-checker. |
| POST | /api/v1/sales/credit-control/overrides/{id}/reject | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING → REJECTED. Reject the override. |
| GET | /api/v1/sales/credit-control | INVOICES_PAYMENTS.READ | 501 TODO | Per customer: limit, outstanding, overdue buckets, on hold. |
| POST | /api/v1/sales/credit-control/{customerId}/hold | INVOICES_PAYMENTS.APPROVE | 501 TODO | Put a customer on hold (customers.on_hold, hold_reason) and add a credit_events row. |
| POST | /api/v1/sales/credit-control/{customerId}/release | INVOICES_PAYMENTS.APPROVE | 501 TODO | Release the hold and add a credit_events row. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.credit_events` | `CreditEvent` | `domain/CreditEvent.java` |
| `sales.credit_overrides` | `CreditOverride` | `domain/CreditOverride.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-08** orders over the credit limit, or for a customer on hold, need an approved override: `businessrules/br08_credit_limit/CreditLimitRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/CreditOverrideService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/CreditOverrideService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/CreditOverrideService.java` → `approve`: call BR-07, BR-08 before the status changes. Allow one order over the credit limit. BR-07 maker-checker.
- [ ] `service/CreditOverrideService.java` → `reject`: Reject the override.
- [ ] `service/CreditControlExtrasService.java` → `overview` (now 501): Per customer: limit, outstanding, overdue buckets, on hold. Replace `JsonNode` with a DTO record.
- [ ] `service/CreditControlExtrasService.java` → `hold` (now 501): Put a customer on hold (customers.on_hold, hold_reason) and add a credit_events row. Replace `JsonNode` with a DTO record.
- [ ] `service/CreditControlExtrasService.java` → `release` (now 501): Release the hold and add a credit_events row. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr40_credit_control/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-40)` and `NotImplementedYetException`.

## Folder layout

```
fr40_credit_control/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-40-credit-control` works against your endpoints.
