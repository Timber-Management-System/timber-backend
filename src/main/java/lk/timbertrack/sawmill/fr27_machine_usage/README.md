# FR-27 Machine usage

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr27_machine_usage` |
| Java package | `lk.timbertrack.sawmill.fr27_machine_usage` |
| Frontend folder | `src/modules/sawmill/fr-27-machine-usage` in timber-frontend |
| Branch | `feature/fr-27-machine-usage` |
| Owner (week plan) | D14 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sawmill/machine-usage/machines | PRODUCTION.READ | Works | List sawmill.machines (paging, filters, sort, q) |
| GET | /api/v1/sawmill/machine-usage/machines/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/machine-usage/machines | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/machine-usage/machines/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/sawmill/machine-usage/sessions | PRODUCTION.READ | Works | List sawmill.machine_sessions (paging, filters, sort, q) |
| GET | /api/v1/sawmill/machine-usage/sessions/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/machine-usage/sessions | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/machine-usage/sessions/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/sawmill/machine-usage/downtime | PRODUCTION.READ | Works | List sawmill.machine_downtime (paging, filters, sort, q) |
| GET | /api/v1/sawmill/machine-usage/downtime/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/machine-usage/downtime | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/machine-usage/downtime/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/sawmill/machine-usage/utilisation | PRODUCTION.READ | 501 TODO | Run hours, downtime and utilisation % per machine for a date range. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sawmill.machines` | `Machine` | `domain/Machine.java` |
| `sawmill.machine_sessions` | `MachineSession` | `domain/MachineSession.java` |
| `sawmill.machine_downtime` | `MachineDowntime` | `domain/MachineDowntime.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sawmill_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/MachineService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/MachineService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/MachineSessionService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/MachineSessionService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/MachineDowntimeService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/MachineDowntimeService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/MachineUsageExtrasService.java` → `utilisation` (now 501): Run hours, downtime and utilisation % per machine for a date range. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/sawmill/fr27_machine_usage/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-27)` and `NotImplementedYetException`.

## Folder layout

```
fr27_machine_usage/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sawmill/fr-27-machine-usage` works against your endpoints.
