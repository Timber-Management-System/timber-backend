# FR-04 Company licence

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr04_company_licence` |
| Java package | `lk.timbertrack.licence.fr04_company_licence` |
| Frontend folder | `src/modules/licence-permit/fr-04-company-licence` in timber-frontend |
| Branch | `feature/fr-04-company-licence` |
| Owner (week plan) | D03 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

Frontend: `src/modules/licence-permit/fr-04-company-licence`. Permission area LICENCES_PERMITS. No delete (BR-09).

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/licences | READ | Licences with documents and history; filters q, type, status = active / expiring-soon / expired |
| GET | /api/v1/licence-permit/licences/summary | READ | Total, active, expiring soon, expired (FR-04.1) |
| GET | /api/v1/licence-permit/licences/{id} | READ | One licence (404 LICENCE_NOT_FOUND) |
| POST | /api/v1/licence-permit/licences | CREATE | Register; 409 DUPLICATE_LICENCE; expiry after issue (FR-04.2) |
| PUT | /api/v1/licence-permit/licences/{id} | UPDATE | Correct with a reason; 422 NO_CHANGES (FR-04.3) |
| POST | /api/v1/licence-permit/licences/{id}/renew | UPDATE | New period ending later; 422 RENEWAL_NOT_LATER (FR-04.4) |
| GET, POST | /api/v1/licence-permit/licences/{id}/documents | READ / UPDATE | PDF, JPEG or PNG up to 5 MB; 400 INVALID_FILE (FR-04.5) |

Status is derived from the expiry date in Colombo days: expiring-soon at 30 days or fewer (FR-04.6). The history
(CREATED, CORRECTED, RENEWED, DOCUMENT with reason and field changes) is read from the audit log.

## For other modules

`CompanyLicenceService.ref(id)`, `byNumber(no)`, `validToday()` and `requireValidFor(id, until)`: BR-06, the licence must be
ACTIVE, not expired and valid through `until` (PERMIT_NOT_VALID otherwise). Used by FR-05.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.company_licences` | `CompanyLicence` | `domain/CompanyLicence.java` |
| `licence.licence_documents` | `LicenceDocument` | `domain/LicenceDocument.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-06** expired or suspended licences and permits block new work: `businessrules/br06_expired_licence_block/ExpiredLicenceBlockRule.java`

Call the rule class from your service. Never copy its logic.

## Status

Done, with tests in `src/test/java/lk/timbertrack/licence/fr04_company_licence/`.

## Folder layout

```
fr04_company_licence/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-04-company-licence` works against your endpoints.
