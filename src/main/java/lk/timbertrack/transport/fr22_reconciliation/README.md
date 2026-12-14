# FR-22 Trip reconciliation

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/transport/fr22_reconciliation` |
| Java package | `lk.timbertrack.transport.fr22_reconciliation` |
| Frontend folder | `src/modules/transport/fr-22-reconciliation` in timber-frontend |
| Branch | `feature/fr-22-reconciliation` |
| Owner (week plan) | D12 |
| Permission area | `TRANSPORT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/transport/reconciliation/trips | TRANSPORT.READ | Works | List transport.reconciliations (paging, filters, sort, q) |
| GET | /api/v1/transport/reconciliation/trips/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/reconciliation/trips | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/reconciliation/trips/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/transport/reconciliation/trips/{id}/approve | TRANSPORT.APPROVE | Works + TODO checks | FLAGGED → APPROVED. Accept a flagged difference with a reason. BR-07: approver must not be the maker. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `transport.reconciliations` | `Reconciliation` | `domain/Reconciliation.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__transport_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-11** received m³ must be within the tolerance of dispatched m³, otherwise a variance case: `businessrules/br11_transport_tolerance/TransportToleranceRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ReconciliationService.java` → `beforeCreate`: On create: BR-11 TransportToleranceRule decides MATCHED or FLAGGED from expected_m3 and received_m3 (default tolerance 2%).
- [ ] `service/ReconciliationService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ReconciliationService.java` → `approve`: call BR-07, BR-11 before the status changes. Accept a flagged difference with a reason. BR-07: approver must not be the maker.
- [ ] Tests: add `src/test/java/lk/timbertrack/transport/fr22_reconciliation/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-22)` and `NotImplementedYetException`.

## Folder layout

```
fr22_reconciliation/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/transport/fr-22-reconciliation` works against your endpoints.
