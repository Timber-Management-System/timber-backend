# FR-38 Dispatch

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr38_dispatch` |
| Java package | `lk.timbertrack.sales.fr38_dispatch` |
| Frontend folder | `src/modules/sales/fr-38-dispatch` in timber-frontend |
| Branch | `feature/fr-38-dispatch` |
| Owner (week plan) | D18 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/dispatches | CUSTOMERS_SALES.READ | Works | List sales.dispatches (paging, filters, sort, q) |
| GET | /api/v1/sales/dispatches/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/dispatches | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/dispatches/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/dispatches/{id}/dispatch | CUSTOMERS_SALES.UPDATE | Works + TODO checks | SCHEDULED → IN_TRANSIT. Load and leave: BR-05 stock available, BR-08 credit OK, post an OUT movement per line. |
| POST | /api/v1/sales/dispatches/{id}/deliver | CUSTOMERS_SALES.UPDATE | Works + TODO checks | IN_TRANSIT → DELIVERED. Record delivery (received_by, delivered_at). |
| POST | /api/v1/sales/dispatches/{id}/cancel | CUSTOMERS_SALES.APPROVE | Works + TODO checks | SCHEDULED → CANCELLED. Cancel a scheduled dispatch. |
| GET | /api/v1/sales/dispatches/{id}/lines | CUSTOMERS_SALES.READ | Works | List sales.dispatch_lines |
| POST | /api/v1/sales/dispatches/{id}/lines | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.dispatch_lines row |
| GET | /api/v1/sales/dispatches/{id}/note | CUSTOMERS_SALES.READ | 501 TODO | Printable dispatch note (PDF). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.dispatches` | `Dispatch` | `domain/Dispatch.java` |
| `sales.dispatch_lines` | `DispatchLine` | `domain/DispatchLine.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`
- **BR-08** orders over the credit limit, or for a customer on hold, need an approved override: `businessrules/br08_credit_limit/CreditLimitRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/DispatchService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/DispatchService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/DispatchService.java` → `dispatch`: call BR-05, BR-08 before the status changes. Load and leave: BR-05 stock available, BR-08 credit OK, post an OUT movement per line.
- [ ] `service/DispatchService.java` → `deliver`: Record delivery (received_by, delivered_at).
- [ ] `service/DispatchService.java` → `cancel`: Cancel a scheduled dispatch.
- [ ] `service/DispatchService.java` → `addDispatchLine`: check the parent status allows new lines.
- [ ] `service/DispatchExtrasService.java` → `note` (now 501): Printable dispatch note (PDF). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr38_dispatch/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-38)` and `NotImplementedYetException`.

## Folder layout

```
fr38_dispatch/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-38-dispatch` works against your endpoints.
