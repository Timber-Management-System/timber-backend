# FR-34 Stock valuation

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr34_stock_valuation` |
| Java package | `lk.timbertrack.inventory.fr34_stock_valuation` |
| Frontend folder | `src/modules/inventory/fr-34-stock-valuation` in timber-frontend |
| Branch | `feature/fr-34-stock-valuation` |
| Owner (week plan) | D15 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/stock-valuation | INVENTORY.READ | Works | List inventory.stock_valuation_snapshots (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-valuation/{id} | INVENTORY.READ | Works | Get one row |
| POST | /api/v1/inventory/stock-valuation/snapshots | INVENTORY.UPDATE | 501 TODO | Store today's valuation (one row per stock item, unit_cost x on_hand_m3). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.stock_valuation_snapshots` | `StockValuationSnapshot` | `domain/StockValuationSnapshot.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__inventory_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/StockValuationExtrasService.java` → `takeSnapshot` (now 501): Store today's valuation (one row per stock item, unit_cost x on_hand_m3). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/inventory/fr34_stock_valuation/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-34)` and `NotImplementedYetException`.

## Folder layout

```
fr34_stock_valuation/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-34-stock-valuation` works against your endpoints.
