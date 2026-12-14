# FR-46 Costing

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr46_costing` |
| Java package | `lk.timbertrack.finance.fr46_costing` |
| Frontend folder | `src/modules/finance/fr-46-costing` in timber-frontend |
| Branch | `feature/fr-46-costing` |
| Owner (week plan) | D21 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/costing/rates | INVOICES_PAYMENTS.READ | Works | List finance.cost_rates (paging, filters, sort, q) |
| GET | /api/v1/finance/costing/rates/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/costing/rates | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/finance/costing/rates/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/finance/costing/rates/{id}/approve | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING → APPROVED. Approve the rate. BR-07 maker-checker. |
| POST | /api/v1/finance/costing/rates/{id}/reject | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING → REJECTED. Reject the rate. |
| GET | /api/v1/finance/costing/entries | INVOICES_PAYMENTS.READ | Works | List finance.cost_entries (paging, filters, sort, q) |
| GET | /api/v1/finance/costing/entries/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| GET | /api/v1/finance/costing | INVOICES_PAYMENTS.READ | 501 TODO | Cost per processing order / batch: logs, labour, machine, transport, overhead. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `finance.cost_rates` | `CostRate` | `domain/CostRate.java` |
| `finance.cost_entries` | `CostEntry` | `domain/CostEntry.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__finance_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/CostRateService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/CostRateService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/CostRateService.java` → `approve`: call BR-07 before the status changes. Approve the rate. BR-07 maker-checker.
- [ ] `service/CostRateService.java` → `reject`: Reject the rate.
- [ ] `service/CostingExtrasService.java` → `costPerBatch` (now 501): Cost per processing order / batch: logs, labour, machine, transport, overhead. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/finance/fr46_costing/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-46)` and `NotImplementedYetException`.

## Folder layout

```
fr46_costing/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/finance/fr-46-costing` works against your endpoints.
