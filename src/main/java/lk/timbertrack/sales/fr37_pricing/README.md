# FR-37 Pricing

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr37_pricing` |
| Java package | `lk.timbertrack.sales.fr37_pricing` |
| Frontend folder | `src/modules/sales/fr-37-pricing` in timber-frontend |
| Branch | `feature/fr-37-pricing` |
| Owner (week plan) | D17 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/price-lists | CUSTOMERS_SALES.READ | Works | List sales.price_lists (paging, filters, sort, q) |
| GET | /api/v1/sales/price-lists/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/price-lists | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/price-lists/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/price-lists/{id}/submit | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DRAFT/REJECTED → PENDING. Send the price for approval. |
| POST | /api/v1/sales/price-lists/{id}/approve | CUSTOMERS_SALES.APPROVE | Works + TODO checks | PENDING → APPROVED. Approve the price. BR-07 maker-checker. |
| POST | /api/v1/sales/price-lists/{id}/reject | CUSTOMERS_SALES.APPROVE | Works + TODO checks | PENDING → REJECTED. Reject the price. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.price_lists` | `PriceList` | `domain/PriceList.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/PriceListService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/PriceListService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/PriceListService.java` → `submit`: Send the price for approval.
- [ ] `service/PriceListService.java` → `approve`: call BR-07 before the status changes. Approve the price. BR-07 maker-checker.
- [ ] `service/PriceListService.java` → `reject`: Reject the price.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr37_pricing/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-37)` and `NotImplementedYetException`.

## Folder layout

```
fr37_pricing/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-37-pricing` works against your endpoints.
