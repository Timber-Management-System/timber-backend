# FR-34 Stock Valuation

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

"Works" = implemented and covered by tests.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | `/api/v1/inventory/stock-valuation` | INVENTORY.READ | Works | List inventory.stock_valuation_snapshots (paging, filters, sort, q) |
| GET | `/api/v1/inventory/stock-valuation/{id}` | INVENTORY.READ | Works | Get one valuation snapshot |
| POST | `/api/v1/inventory/stock-valuation/snapshots` | INVENTORY.UPDATE | Works | Create or refresh today's valuation snapshots |

### Snapshot behavior

- Uses the company business date from `CompanyClock`.
- Reads stock items directly from `inventory.stock_items`.
- Stores one snapshot per stock item per business day.
- Calculates `value_lkr` using `unit_cost × on_hand_m3`.
- Rounds the calculated value to 2 decimal places.
- Includes stock items with zero quantity.
- Includes stock items with a null unit cost; their `value_lkr` is stored as zero and they are reported in `itemsWithoutCost`.
- Repeated requests on the same day refresh existing snapshots instead of creating duplicate rows.
- Records the snapshot operation in the audit log.
- The POST endpoint does not require a request body.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.stock_valuation_snapshots` | `StockValuationSnapshot` | `domain/StockValuationSnapshot.java` |

The table is created in:

`src/main/resources/db/migration/V2026_12_14_0908__inventory_tables.sql`

Foreign key definitions are in:

`src/main/resources/db/migration/V2026_12_14_0950__foreign_keys.sql`

Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, DTOs and mapper.

## Business rules

No business rule is owned by this FR.

Call the relevant rule class from your service when required. Never copy business-rule logic.

## Implementation status

- [x] Implement `service/StockValuationExtrasService.java` → `takeSnapshot`.
- [x] Use `CompanyClock` for the business date.
- [x] Read stock items from `inventory.stock_items`.
- [x] Create or refresh one valuation snapshot per stock item per day.
- [x] Calculate valuation using `unit_cost × on_hand_m3`.
- [x] Store zero valuation for items without a unit cost and report them in the snapshot summary.
- [x] Record snapshot operations in the audit log.
- [x] Implement the POST endpoint without a request body.
- [x] Add API integration tests for snapshot creation, reading, permissions, authentication, missing unit cost and repeated requests.

## Tests

Test file:

`src/test/java/lk/timbertrack/inventory/fr34_stock_valuation/StockValuationApiTest.java`

Covered scenarios:

1. Create and read a stock valuation snapshot.
2. Auditor can read but cannot create snapshots.
3. Unauthenticated users cannot access stock valuation.
4. Stock items without a unit cost are included.
5. Repeated snapshot requests refresh the existing row without creating duplicates.

Latest verification before merge conflict resolution:

- Tests run: 60
- Failures: 0
- Errors: 0
- Skipped: 0
- Build: SUCCESS

Run verification again after resolving the merge conflicts.

## Folder layout

```text
fr34_stock_valuation/
├── api/          Controllers (HTTP only) and API DTOs
├── service/      Business logic and mappers
├── domain/       JPA entities
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- No `NotImplementedYetException` remains in this package.
- FR-34 tests cover the implemented endpoints and important error cases.
- `./mvnw verify` passes.
- The frontend screen in `src/modules/inventory/fr-34-stock-valuation` works against these endpoints.
- Cross-module dependencies are agreed with the relevant module owner before PR submission.
