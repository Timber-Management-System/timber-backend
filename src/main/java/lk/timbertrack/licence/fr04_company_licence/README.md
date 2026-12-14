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

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/licences | LICENCES_PERMITS.READ | Works | List licence.company_licences (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/licences/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/licences | LICENCES_PERMITS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/licence-permit/licences/{id} | LICENCES_PERMITS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/licence-permit/licences/{id}/suspend | LICENCES_PERMITS.APPROVE | Works + TODO checks | ACTIVE → SUSPENDED. Suspend a licence. BR-06 then blocks new permits and felling under it. |
| POST | /api/v1/licence-permit/licences/{id}/reinstate | LICENCES_PERMITS.APPROVE | Works + TODO checks | SUSPENDED → ACTIVE. Reinstate a suspended licence. |
| GET | /api/v1/licence-permit/licences/{id}/documents | LICENCES_PERMITS.READ | Works | List licence.licence_documents |
| POST | /api/v1/licence-permit/licences/{id}/documents | LICENCES_PERMITS.UPDATE | Works + TODO checks | Add a licence.licence_documents row |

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

## Your TODO list

- [ ] `service/CompanyLicenceService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/CompanyLicenceService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/CompanyLicenceService.java` → `suspend`: call BR-06 before the status changes. Suspend a licence. BR-06 then blocks new permits and felling under it.
- [ ] `service/CompanyLicenceService.java` → `reinstate`: Reinstate a suspended licence.
- [ ] `service/CompanyLicenceService.java` → `addLicenceDocument`: check the parent status allows new documents.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr04_company_licence/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-04)` and `NotImplementedYetException`.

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
