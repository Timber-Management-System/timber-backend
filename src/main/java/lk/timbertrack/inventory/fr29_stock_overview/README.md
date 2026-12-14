# FR-29 Stock overview

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr29_stock_overview` |
| Java package | `lk.timbertrack.inventory.fr29_stock_overview` |
| Frontend folder | `src/modules/inventory/fr-29-stock-overview` in timber-frontend |
| Branch | `feature/fr-29-stock-overview` |
| Owner (week plan) | D15 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/stock-overview | INVENTORY.READ | Works | List inventory.stock_items (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-overview/{id} | INVENTORY.READ | Works | Get one row |
| POST | /api/v1/inventory/stock-overview | INVENTORY.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| GET | /api/v1/inventory/stock-overview/reservations | INVENTORY.READ | Works | List inventory.stock_reservations (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-overview/reservations/{id} | INVENTORY.READ | Works | Get one row |
| GET | /api/v1/inventory/stock-overview/summary | INVENTORY.READ | 501 TODO | Totals by species, grade and status for the overview cards. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.stock_items` | `StockItem` | `domain/StockItem.java` |
| `inventory.stock_reservations` | `StockReservation` | `domain/StockReservation.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__inventory_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/StockItemService.java` → `beforeCreate`: Quantities (on_hand_m3, reserved_m3) change only through stock movements (FR-31), never through this resource.
- [ ] `service/StockOverviewExtrasService.java` → `summary` (now 501): Totals by species, grade and status for the overview cards. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/inventory/fr29_stock_overview/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-29)` and `NotImplementedYetException`.

## Folder layout

```
fr29_stock_overview/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-29-stock-overview` works against your endpoints.
