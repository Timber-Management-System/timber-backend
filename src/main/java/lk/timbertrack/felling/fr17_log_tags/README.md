# FR-17 Log tags

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr17_log_tags` |
| Java package | `lk.timbertrack.felling.fr17_log_tags` |
| Frontend folder | `src/modules/felling/fr-17-log-tags` in timber-frontend |
| Branch | `feature/fr-17-log-tags` |
| Owner (week plan) | D09 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/felling/logs | TREES_FELLING.READ | Works | List felling.logs (paging, filters, sort, q) |
| GET | /api/v1/felling/logs/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/logs | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/logs/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/felling/logs/{id}/void | TREES_FELLING.APPROVE | Works + TODO checks | ACTIVE → VOIDED. Void a wrongly tagged log (BR-09: never delete). |
| GET | /api/v1/felling/logs/{id}/label | TREES_FELLING.READ | 501 TODO | Printable QR label (PDF) for one log tag. Use OpenPDF. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `felling.logs` | `TimberLog` | `domain/TimberLog.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__felling_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-03** every log links back to a felled tree and its permit: `businessrules/br03_log_traceability/LogTraceabilityRule.java`
- **BR-13** one approved volume formula (Smalian / Huber / Newton) and rounding for every m³: `businessrules/br13_volume_method/VolumeCalculator.java`
- **BR-15** volumes are compared on the same bark basis (over or under bark): `businessrules/br15_bark_basis/BarkBasisRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/TimberLogService.java` → `beforeCreate`: On create: BR-03 felled_tree_id is required (LogTraceabilityRule); BR-13 compute volume_m3 with VolumeCalculator using the APPROVED volume settings; BR-15 check the bark basis.
- [ ] `service/TimberLogService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/TimberLogService.java` → `void`: Void a wrongly tagged log (BR-09: never delete).
- [ ] `service/LogTagsExtrasService.java` → `label` (now 501): Printable QR label (PDF) for one log tag. Use OpenPDF. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/felling/fr17_log_tags/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-17)` and `NotImplementedYetException`.

## Folder layout

```
fr17_log_tags/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/felling/fr-17-log-tags` works against your endpoints.
