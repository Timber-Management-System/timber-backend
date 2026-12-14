# FR-28 Quality grading

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr28_quality_grading` |
| Java package | `lk.timbertrack.sawmill.fr28_quality_grading` |
| Frontend folder | `src/modules/sawmill/fr-28-quality-grading` in timber-frontend |
| Branch | `feature/fr-28-quality-grading` |
| Owner (week plan) | D14 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sawmill/quality-grading | PRODUCTION.READ | Works | List sawmill.quality_inspections (paging, filters, sort, q) |
| GET | /api/v1/sawmill/quality-grading/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/quality-grading | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/quality-grading/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/sawmill/quality-grading/{id}/evidence | PRODUCTION.READ | Works | List sawmill.inspection_evidence |
| POST | /api/v1/sawmill/quality-grading/{id}/evidence | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.inspection_evidence row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sawmill.quality_inspections` | `QualityInspection` | `domain/QualityInspection.java` |
| `sawmill.inspection_evidence` | `InspectionEvidence` | `domain/InspectionEvidence.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sawmill_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/QualityInspectionService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/QualityInspectionService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/QualityInspectionService.java` → `addInspectionEvidence`: check the parent status allows new evidence.
- [ ] Tests: add `src/test/java/lk/timbertrack/sawmill/fr28_quality_grading/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-28)` and `NotImplementedYetException`.

## Folder layout

```
fr28_quality_grading/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sawmill/fr-28-quality-grading` works against your endpoints.
