# FR-05 Felling permit

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr05_felling_permit` |
| Java package | `lk.timbertrack.licence.fr05_felling_permit` |
| Frontend folder | `src/modules/licence-permit/fr-05-felling-permit` in timber-frontend |
| Branch | `feature/fr-05-felling-permit` |
| Owner (week plan) | D03 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/felling-permits | LICENCES_PERMITS.READ | Works | List licence.felling_permits (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/felling-permits/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/felling-permits | LICENCES_PERMITS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/licence-permit/felling-permits/{id} | LICENCES_PERMITS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/licence-permit/felling-permits/{id}/submit | LICENCES_PERMITS.UPDATE | Works + TODO checks | DRAFT/REJECTED → PENDING. Send the permit for approval. BR-06: the company licence must be ACTIVE and not expired. |
| POST | /api/v1/licence-permit/felling-permits/{id}/approve | LICENCES_PERMITS.APPROVE | Works + TODO checks | PENDING → ACTIVE. Approve the permit. BR-07: approver must not be the maker. |
| POST | /api/v1/licence-permit/felling-permits/{id}/reject | LICENCES_PERMITS.APPROVE | Works + TODO checks | PENDING → REJECTED. Reject the permit with a reason. |
| POST | /api/v1/licence-permit/felling-permits/{id}/suspend | LICENCES_PERMITS.APPROVE | Works + TODO checks | ACTIVE → SUSPENDED. Suspend an active permit (store the reason in suspend_reason). |
| POST | /api/v1/licence-permit/felling-permits/{id}/close | LICENCES_PERMITS.APPROVE | Works + TODO checks | ACTIVE/SUSPENDED → CLOSED. Close the permit when felling is finished. |
| GET | /api/v1/licence-permit/felling-permits/{id}/lots | LICENCES_PERMITS.READ | Works | List licence.permit_lots |
| POST | /api/v1/licence-permit/felling-permits/{id}/lots | LICENCES_PERMITS.UPDATE | Works + TODO checks | Add a licence.permit_lots row |
| GET | /api/v1/licence-permit/felling-permits/{id}/species-quotas | LICENCES_PERMITS.READ | Works | List licence.permit_species_quotas |
| POST | /api/v1/licence-permit/felling-permits/{id}/species-quotas | LICENCES_PERMITS.UPDATE | Works + TODO checks | Add a licence.permit_species_quotas row |
| GET | /api/v1/licence-permit/felling-permits/{id}/amendments | LICENCES_PERMITS.READ | Works | List licence.permit_amendments |
| POST | /api/v1/licence-permit/felling-permits/{id}/amendments | LICENCES_PERMITS.UPDATE | Works + TODO checks | Add a licence.permit_amendments row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.felling_permits` | `FellingPermit` | `domain/FellingPermit.java` |
| `licence.permit_lots` | `PermitLot` | `domain/PermitLot.java` |
| `licence.permit_species_quotas` | `PermitSpeciesQuota` | `domain/PermitSpeciesQuota.java` |
| `licence.permit_amendments` | `PermitAmendment` | `domain/PermitAmendment.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-01** permit quota (trees and m³ per species can never pass the permit): `businessrules/br01_permit_quota/PermitQuotaRule.java`
- **BR-06** expired or suspended licences and permits block new work: `businessrules/br06_expired_licence_block/ExpiredLicenceBlockRule.java`
- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/FellingPermitService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/FellingPermitService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/FellingPermitService.java` → `submit`: call BR-06 before the status changes. Send the permit for approval. BR-06: the company licence must be ACTIVE and not expired.
- [ ] `service/FellingPermitService.java` → `approve`: call BR-07 before the status changes. Approve the permit. BR-07: approver must not be the maker.
- [ ] `service/FellingPermitService.java` → `reject`: Reject the permit with a reason.
- [ ] `service/FellingPermitService.java` → `suspend`: Suspend an active permit (store the reason in suspend_reason).
- [ ] `service/FellingPermitService.java` → `close`: Close the permit when felling is finished.
- [ ] `service/FellingPermitService.java` → `addPermitLot`: check the parent status allows new lots.
- [ ] `service/FellingPermitService.java` → `addPermitSpeciesQuota`: check the parent status allows new species-quotas.
- [ ] `service/FellingPermitService.java` → `addPermitAmendment`: check the parent status allows new amendments.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr05_felling_permit/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-05)` and `NotImplementedYetException`.

## Folder layout

```
fr05_felling_permit/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-05-felling-permit` works against your endpoints.
