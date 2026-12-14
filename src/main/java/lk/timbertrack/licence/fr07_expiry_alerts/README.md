# FR-07 Expiry alerts

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr07_expiry_alerts` |
| Java package | `lk.timbertrack.licence.fr07_expiry_alerts` |
| Frontend folder | `src/modules/licence-permit/fr-07-expiry-alerts` in timber-frontend |
| Branch | `feature/fr-07-expiry-alerts` |
| Owner (week plan) | D04 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/expiry | LICENCES_PERMITS.READ | Works | List licence.expiry_alerts (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/expiry/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/expiry/{id}/acknowledge | LICENCES_PERMITS.UPDATE | 501 TODO | Acknowledge an alert (set acknowledged_by to the current user). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.expiry_alerts` | `ExpiryAlert` | `domain/ExpiryAlert.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-06** expired or suspended licences and permits block new work: `businessrules/br06_expired_licence_block/ExpiredLicenceBlockRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ExpiryAlertService.java` → `acknowledge` (now 501): Acknowledge an alert (set acknowledged_by to the current user).
- [ ] `service/ExpiryAlertJob.java`: Every morning: find licences, felling permits, transport permits, permit documents, vehicle insurance and driver licences that expire in 30, 14, 7 or 0 days; insert one expiry_alerts row per (document, threshold) with ON CONFLICT DO NOTHING; create a notification for each new row.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr07_expiry_alerts/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-07)` and `NotImplementedYetException`.

## Folder layout

```
fr07_expiry_alerts/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers, scheduled job
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-07-expiry-alerts` works against your endpoints.
