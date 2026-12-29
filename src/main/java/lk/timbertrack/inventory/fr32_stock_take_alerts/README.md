# FR-32 Stock take and alerts

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr32_stock_take_alerts` |
| Java package | `lk.timbertrack.inventory.fr32_stock_take_alerts` |
| Frontend folder | `src/modules/inventory/fr-32-stock-take-alerts` in timber-frontend |
| Branch | `feature/fr-32-stock-take-alerts` |
| Owner (week plan) | D16 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/stock-take/records | INVENTORY.READ | Works | List inventory.stock_take_sessions (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-take/records/{id} | INVENTORY.READ | Works | Get one row |
| POST | /api/v1/inventory/stock-take/records | INVENTORY.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/inventory/stock-take/records/{id} | INVENTORY.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/inventory/stock-take/records/{id}/submit | INVENTORY.UPDATE | Works + TODO checks | OPEN → SUBMITTED. Submit the counts. |
| POST | /api/v1/inventory/stock-take/records/{id}/approve | INVENTORY.APPROVE | Works + TODO checks | SUBMITTED → APPROVED. Approve: create a stock adjustment for each variance (BR-09). BR-07 maker-checker. |
| GET | /api/v1/inventory/stock-take/records/{id}/counts | INVENTORY.READ | Works | List inventory.stock_take_counts |
| POST | /api/v1/inventory/stock-take/records/{id}/counts | INVENTORY.UPDATE | Works + TODO checks | Add a inventory.stock_take_counts row |
| PUT | /api/v1/inventory/stock-take/thresholds/{itemId} | INVENTORY.UPDATE | Works | Set the minimum stock level (m³) of an item |
| GET | /api/v1/inventory/stock-take/alerts | INVENTORY.READ | Works | Items below min_threshold_m3 and counts with a variance. |
| GET | /api/v1/inventory/stock-take/sessions | INVENTORY.READ | Works | Sessions for the page's picker (location name, line count), newest first |
| GET | /api/v1/inventory/stock-take/lines?sessionId= | INVENTORY.READ | Works | Counted lines of a session with item, species, grade, location and who counted (default: newest session) |
| POST | /api/v1/inventory/stock-take/lines/{id}/approve | INVENTORY.APPROVE | Works | Reconcile one line: `{adjustmentType, reasonCode, auditNote}` books the variance as a stock adjustment (BR-09); the counter and the session starter cannot approve (BR-07) |
| POST | /api/v1/inventory/stock-take/lines/{id}/reject | INVENTORY.APPROVE | Works | Send one line back for a recount: `{reason}` → PENDING_APPROVAL |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.stock_take_sessions` | `StockTakeSession` | `domain/StockTakeSession.java` |
| `inventory.stock_take_counts` | `StockTakeCount` | `domain/StockTakeCount.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__inventory_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/StockTakeService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [x] `service/StockTakeService.java` → `beforeUpdate`: block changes the current status does not allow.
- [x] `service/StockTakeService.java` → `submit`: Submit the counts.
- [x] `service/StockTakeService.java` → `approve`: call BR-07, BR-09 before the status changes. Approve: create a stock adjustment for each variance (BR-09). BR-07 maker-checker.
- [x] `service/StockTakeService.java` → `addStockTakeCount`: check the parent status allows new counts.
- [x] `service/StockTakeAlertsExtrasService.java` → `alerts` (now 501): Items below min_threshold_m3 and counts with a variance. Replace `JsonNode` with a DTO record.
- [x] Tests: add `src/test/java/lk/timbertrack/inventory/fr32_stock_take_alerts/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-32)` and `NotImplementedYetException`.

## Folder layout

```
fr32_stock_take_alerts/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-32-stock-take-alerts` works against your endpoints.
