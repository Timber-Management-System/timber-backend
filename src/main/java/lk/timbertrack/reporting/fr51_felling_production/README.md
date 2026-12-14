# FR-51 Felling and production report

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr51_felling_production` |
| Java package | `lk.timbertrack.reporting.fr51_felling_production` |
| Frontend folder | `src/modules/reports/fr-51-felling-production` in timber-frontend |
| Branch | `feature/fr-51-felling-production` |
| Owner (week plan) | D08 |
| Permission area | `REPORTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/reports/felling-production | REPORTS.READ | 501 TODO | Trees felled, logs, m3 in and out, recovery %, wastage, by period and site. |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-14** input m³ = output m³ + wastage m³ within tolerance: `businessrules/br14_yield_wastage/YieldWastageRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/FellingProductionService.java` → `report` (now 501): Trees felled, logs, m3 in and out, recovery %, wastage, by period and site. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/reporting/fr51_felling_production/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-51)` and `NotImplementedYetException`.

## Folder layout

```
fr51_felling_production/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/reports/fr-51-felling-production` works against your endpoints.
